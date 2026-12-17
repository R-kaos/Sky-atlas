package com.atlassky.app.vision

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.res.Configuration
import com.atlassky.core.ScreenReading
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import com.atlassky.app.MainActivity
import com.atlassky.core.FrameChangeDetector

/**
 * On-device visual stream: consent-gated MediaProjection -> ImageReader -> aggregate metrics.
 *
 * A separate explicit gesture enables a single local OCR pass. No upload or recording.
 * Runs only with an explicit Android screen-sharing grant and a foreground notification.
 */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var workerThread: HandlerThread? = null
    private var workerHandler: Handler? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val detector = FrameChangeDetector()
    private var framesProcessed = 0L
    private var framesChanged = 0L
    private var lastProcessedMs = 0L
    private var startedForeground = false
    @Volatile private var ending = false

    @Volatile private var request = 0L
    @Volatile private var readNext = 0L
    private var analyzer: VisionAnalyzer? = null
    private var registered = false
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) finishSession("Tela desligada. Visão encerrada.")
        }
    }

    private fun visibleNotification(): Boolean {
        val manager = getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled() &&
            (manager.getNotificationChannel(NOTIFICATION_CHANNEL)?.importance ?: 0) > 0
    }

    private val checkPrivacy = object : Runnable {
        override fun run() {
            if (ending) return
            if (!visibleNotification() || getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) {
                finishSession("Tela bloqueada ou notificações desativadas.")
            } else mainHandler.postDelayed(this, 2000)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (Build.VERSION.SDK_INT < 34 && !ending) {
            val (width, height) = screenDimensions()
            projectionCallback.onCapturedContentResize(width, height)
        }
    }

    private fun bounded(width: Int, height: Int): Pair<Int, Int> {
        val scale = minOf(1.0, 1600.0 / maxOf(width, height))
        return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post { finishSession("Compartilhamento encerrado pelo Android.") }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width <= 0 || height <= 0 || ending) return
            workerHandler?.post {
                if (!ending) {
                    try {
                        val (w, h) = bounded(width, height)
                        resizeSurface(w, h)
                    } catch (e: RuntimeException) {
                        mainHandler.post { finishSession("Falha ao redimensionar a captura.", true) }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> finishSession("Captura interrompida por você.")
            ACTION_READ -> if (projection != null && !ending) requestReading() else stopSelf(startId)
            ACTION_START -> {
                if (projection != null || startedForeground || ending) return START_NOT_STICKY
                val consent = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(EXTRA_CONSENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<Intent>(EXTRA_CONSENT)
                }
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                if (resultCode != Activity.RESULT_OK || consent == null) {
                    finishSession("O Android não concedeu acesso à tela.", true)
                } else {
                    startCapture(resultCode, consent)
                }
            }
            else -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, consent: Intent) {
        VisionSession.publish(VisionSnapshot(
            phase = VisionPhase.STARTING,
            message = "Preparando a captura autorizada..."
        ))

        try {
            createNotificationChannel()
            if (!visibleNotification()) {
                finishSession("Ative as notificações da visão para ter acesso a Parar.", true)
                return
            }
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION_ID, buildNotification())
            }
            startedForeground = true
            registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
            registered = true
            mainHandler.post(checkPrivacy)

            val thread = HandlerThread("AtlasVisionFrames").also { it.start() }
            workerThread = thread
            workerHandler = Handler(thread.looper)

            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val currentProjection = manager.getMediaProjection(resultCode, consent)
                ?: error("Não foi possível iniciar a projeção.")
            projection = currentProjection

            // Android 14+: callback must be registered BEFORE createVirtualDisplay().
            currentProjection.registerCallback(projectionCallback, workerHandler)

            val (width, height) = screenDimensions().let { bounded(it.first, it.second) }
            val density = resources.displayMetrics.densityDpi
            val initialReader = newReader(width, height)
            reader = initialReader
            display = currentProjection.createVirtualDisplay(
                "ATLAS Screen Vision",
                width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                initialReader.surface, null, workerHandler
            )
            VisionSession.publish(VisionSnapshot(
                phase = VisionPhase.ACTIVE,
                message = "Compartilhando tela · aguardando quadros."
            ))
        } catch (e: Exception) {
            finishSession("Não foi possível iniciar a visão: " +
                (e.message?.take(100) ?: "erro de permissão ou dispositivo"), true)
        }
    }

    private fun screenDimensions(): Pair<Int, Int> {
        val manager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= 30) {
            val bounds = manager.maximumWindowMetrics.bounds
            Pair(bounds.width().coerceAtLeast(1), bounds.height().coerceAtLeast(1))
        } else {
            @Suppress("DEPRECATION")
            val metrics = DisplayMetrics().also { manager.defaultDisplay.getRealMetrics(it) }
            Pair(metrics.widthPixels.coerceAtLeast(1), metrics.heightPixels.coerceAtLeast(1))
        }
    }

    private fun newReader(width: Int, height: Int): ImageReader {
        return ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3).also {
            it.setOnImageAvailableListener({ source -> processFrame(source) }, workerHandler)
        }
    }

    private fun requestReading() {
        val state = VisionSession.state.value
        if (state.phase != VisionPhase.ACTIVE || state.analyzing) return
        val id = ++request
        VisionSession.active { it.copy(analyzing = true, reading = null,
            analysis = "Leitura em 5 s · volte à tela desejada") }
        mainHandler.postDelayed({
            if (ending || request != id) return@postDelayed
            VisionSession.active { it.copy(analysis = "Lendo um quadro localmente…") }
            workerHandler?.post {
                val current = reader
                if (!ending && request == id && current != null) {
                    try {
                        // A fresh surface also produces a frame for a static shared window.
                        resizeSurface(current.width, current.height, refresh = true)
                        readNext = id
                    } catch (_: RuntimeException) {
                        mainHandler.post { finishSession("Não foi possível atualizar a superfície.", true) }
                    }
                }
            }
        }, 5000)
        mainHandler.postDelayed({
            if (request == id && VisionSession.state.value.analyzing) {
                finishSession("Tempo esgotado na leitura. Compartilhamento encerrado.")
            }
        }, 20000)
    }

    private fun analyzeOnce(image: android.media.Image, id: Long) {
        val start = SystemClock.elapsedRealtime()
        fun complete(reading: ScreenReading?, message: String) {
            if (ending || request != id) return
            val runtime = Runtime.getRuntime()
            VisionSession.active { it.copy(reading = reading, analysis = message, analyzing = false,
                latencyMs = SystemClock.elapsedRealtime() - start,
                heapMb = (runtime.totalMemory() - runtime.freeMemory()) / 1048576) }
            if (reading != null) mainHandler.postDelayed({
                if (!ending && request == id) VisionSession.active {
                    it.copy(reading = null, analysis = "Leitura expirada.")
                }
            }, 45000)
        }
        try {
            val engine = analyzer ?: VisionAnalyzer().also { analyzer = it }
            engine.read(image, ::complete)
        } catch (_: RuntimeException) {
            mainHandler.post { complete(null, "OCR indisponível neste aparelho.") }
        }
    }

    private fun processFrame(source: ImageReader) {
        if (ending || source !== reader) return
        var failure = false
        val image = try {
            source.acquireLatestImage()
        } catch (e: IllegalStateException) {
            return
        } ?: return

        try {
            val now = SystemClock.elapsedRealtime()
            val id = readNext
            if (id != 0L && id == request) {
                readNext = 0
                analyzeOnce(image, id)
            }
            if (now - lastProcessedMs >= MIN_FRAME_INTERVAL_MS) {
                lastProcessedMs = now
                val luminanceGrid = LuminanceSampler.read(image)
                val result = detector.inspect(luminanceGrid)
                framesProcessed++
                if (result.changed) framesChanged++
                if (framesProcessed == 1L || framesProcessed % 4 == 0L)
                    VisionSession.frameProcessed(framesProcessed, framesChanged, result.changedPixelsPercent)
            }
        } catch (e: RuntimeException) {
            failure = true
        } finally {
            image.close()
        }

        if (failure) {
            mainHandler.post { finishSession("Falha durante a análise de quadros.", true) }
        }
    }

    /** Resizes an existing virtual display; never creates a second one from the same token. */
    private fun resizeSurface(width: Int, height: Int, refresh: Boolean = false) {
        val current = reader ?: return
        if (!refresh && current.width == width && current.height == height) return
        val replacement = newReader(width, height)
        try {
            display?.resize(width, height, resources.displayMetrics.densityDpi)
            display?.surface = replacement.surface
        } catch (e: RuntimeException) {
            replacement.close()
            throw e
        }
        reader = replacement
        current.setOnImageAvailableListener(null, null)
        current.close()
        detector.reset()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL, "ATLAS · visão da tela", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Mostra quando o ATLAS está analisando a tela." }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ScreenCaptureService::class.java).apply { action = ACTION_STOP }
        val stopAction = PendingIntent.getService(this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val readAction = PendingIntent.getService(this, 3,
            Intent(this, ScreenCaptureService::class.java).setAction(ACTION_READ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val openIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openAction = PendingIntent.getActivity(this, 2, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        return Notification.Builder(this, NOTIFICATION_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("ATLAS SKY · visão ativa")
            .setContentText("Analisando alterações da tela localmente. Toque para abrir.")
            .setContentIntent(openAction)
            .setOngoing(true)
            .apply {
                if (Build.VERSION.SDK_INT >= 31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            }
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_media_pause), "Parar visão", stopAction
            ).build())
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_menu_search), "Ler em 5 s", readAction
            ).build())
            .build()
    }

    private fun finishSession(message: String, error: Boolean = false) {
        if (ending) return
        ending = true
        request++
        readNext = 0
        mainHandler.removeCallbacksAndMessages(null)
        if (registered) unregisterReceiver(screenOff)
        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        projection = null
        // Serialize release with resize and pixel access on the frame thread.
        workerHandler?.post {
            reader?.setOnImageAvailableListener(null, null)
            display?.release()
            reader?.close()
            analyzer?.close()
            detector.reset()
        }
        workerThread?.quitSafely()
        workerThread = null
        workerHandler = null
        if (startedForeground) stopForeground(STOP_FOREGROUND_REMOVE)
        startedForeground = false
        VisionSession.publish(VisionSnapshot(
            message = if (error) "Erro: " + message else message
        ))
        stopSelf()
    }

    override fun onDestroy() {
        if (!ending) finishSession("Captura encerrada.")
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.atlassky.app.vision.START"
        const val ACTION_READ = "com.atlassky.app.vision.READ"
        const val ACTION_STOP = "com.atlassky.app.vision.STOP"
        const val EXTRA_RESULT_CODE = "projection_result_code"
        const val EXTRA_CONSENT = "projection_consent_intent"
        private const val NOTIFICATION_ID = 2301
        private const val NOTIFICATION_CHANNEL = "atlas_vision"
        private const val MIN_FRAME_INTERVAL_MS = 125L // max ~8 analyses/second
    }
}
