package com.atlassky.app.vision

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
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
 * No raw frame, screenshot, or pixel data is persisted, uploaded, or exposed to a model.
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

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post { finishSession("Compartilhamento encerrado pelo Android.") }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width <= 0 || height <= 0 || ending) return
            workerHandler?.post {
                if (!ending) {
                    try {
                        resizeSurface(width, height)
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
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION_ID, buildNotification())
            }
            startedForeground = true

            val thread = HandlerThread("AtlasVisionFrames").also { it.start() }
            workerThread = thread
            workerHandler = Handler(thread.looper)

            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val currentProjection = manager.getMediaProjection(resultCode, consent)
                ?: error("Não foi possível iniciar a projeção.")
            projection = currentProjection

            // Android 14+: callback must be registered BEFORE createVirtualDisplay().
            currentProjection.registerCallback(projectionCallback, workerHandler)

            val (width, height) = screenDimensions()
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

    private fun processFrame(source: ImageReader) {
        if (ending) return
        var failure = false
        val image = try {
            source.acquireLatestImage()
        } catch (e: IllegalStateException) {
            return
        } ?: return

        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastProcessedMs >= MIN_FRAME_INTERVAL_MS) {
                lastProcessedMs = now
                val luminanceGrid = LuminanceSampler.read(image)
                val result = detector.inspect(luminanceGrid)
                framesProcessed++
                if (result.changed) framesChanged++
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
    private fun resizeSurface(width: Int, height: Int) {
        val current = reader ?: return
        if (current.width == width && current.height == height) return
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
        val openIntent = Intent(this, MainActivity::class.java)
        val openAction = PendingIntent.getActivity(this, 2, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        return Notification.Builder(this, NOTIFICATION_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("ATLAS SKY · visão ativa")
            .setContentText("Analisando alterações da tela localmente. Toque para abrir.")
            .setContentIntent(openAction)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(
                android.R.drawable.ic_media_pause, "Parar visão", stopAction
            ).build())
            .build()
    }

    private fun finishSession(message: String, error: Boolean = false) {
        if (ending) return
        ending = true
        reader?.setOnImageAvailableListener(null, null)
        display?.release()
        display = null
        reader?.close()
        reader = null
        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        projection = null
        workerThread?.quitSafely()
        workerThread = null
        workerHandler = null
        if (startedForeground) stopForeground(STOP_FOREGROUND_REMOVE)
        startedForeground = false
        detector.reset()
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
        const val ACTION_STOP = "com.atlassky.app.vision.STOP"
        const val EXTRA_RESULT_CODE = "projection_result_code"
        const val EXTRA_CONSENT = "projection_consent_intent"
        private const val NOTIFICATION_ID = 2301
        private const val NOTIFICATION_CHANNEL = "atlas_vision"
        private const val MIN_FRAME_INTERVAL_MS = 125L // max ~8 analyses/second
    }
}
