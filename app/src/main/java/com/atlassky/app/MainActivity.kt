package com.atlassky.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.app.ai.AiPlannerFeature
import com.atlassky.app.apps.AppLaunchDialogs
import com.atlassky.app.intro.AtlasIntro
import com.atlassky.app.design.AtlasAppScreen
import com.atlassky.app.design.AtlasDark
import com.atlassky.app.design.AtlasLight
import com.atlassky.app.design.AtlasPreferences
import com.atlassky.app.design.AtlasSignatureIntro
import com.atlassky.app.design.AtlasThemeSetting
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.isSystemInDarkTheme
import com.atlassky.app.vision.ScreenCaptureService
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSession
import com.atlassky.core.AssistantCommand
import com.atlassky.core.CommandRouter

private val Background = Color(0xFF101114)
private val SurfaceColor = Color(0xFF202226)
private val Accent = Color(0xFFA8BFFF)
private val TextColor = Color(0xFFF5F5F7)

class MainActivity : ComponentActivity() {

    private val captureConsentLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != Activity.RESULT_OK || result.data == null) {
                VisionSession.publish(com.atlassky.app.vision.VisionSnapshot(
                    message = "Compartilhamento cancelado. Nada foi capturado."
                ))
            } else {
                try {
                    VisionSession.publish(com.atlassky.app.vision.VisionSnapshot(
                        phase = VisionPhase.STARTING,
                        message = "Aguardando início do serviço de visão..."
                    ))
                    val service = Intent(this, ScreenCaptureService::class.java).apply {
                        action = ScreenCaptureService.ACTION_START
                        putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                        putExtra(ScreenCaptureService.EXTRA_CONSENT, result.data)
                    }
                    startForegroundService(service)
                } catch (e: RuntimeException) {
                    VisionSession.publish(com.atlassky.app.vision.VisionSnapshot(
                        message = "Não foi possível iniciar a captura. Abra o app e tente novamente."
                    ))
                }
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            // Notificações são opcionais; se negadas, o indicador do sistema e o botão no app continuam.
            openSystemConsent()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // On a cold launch show the cinematic; never restart it when Android
        // recreates the activity (rotation / process restoration).
        val firstLaunch = savedInstanceState == null
        setContent {
            var intro by remember {
                mutableStateOf(if (firstLaunch) "identity" else "")
            }
            Box {
                // Keep the live app composed while replaying the brand animation.
                // Existing screen-capture, launcher, and AI state are not recreated.
                AtlasAppScreen(
                    onStartVision = ::requestVision,
                    onStopVision = ::stopVision,
                    onReplayIdentity = { intro = "identity" },
                    onReplayCosmic = { intro = "cosmic" }
                )
                when (intro) {
                    "identity" -> {
                        val preference = AtlasPreferences.getTheme(this@MainActivity)
                        val dark = when (preference) {
                            AtlasThemeSetting.DARK -> true
                            AtlasThemeSetting.LIGHT -> false
                            AtlasThemeSetting.SYSTEM -> isSystemInDarkTheme()
                        }
                        AtlasSignatureIntro(
                            palette = if (dark) AtlasDark else AtlasLight,
                            reduceMotion = AtlasPreferences.reduceMotion(this@MainActivity),
                            onFinished = { intro = "" }
                        )
                    }
                    "cosmic" -> AtlasIntro(onFinished = { intro = "" })
                }
            }
        }
    }

    private fun requestVision() {
        if (VisionSession.state.value.phase != VisionPhase.IDLE) return
        VisionSession.publish(com.atlassky.app.vision.VisionSnapshot(
            phase = VisionPhase.REQUESTING_PERMISSION,
            message = "Solicitando permissão explícita de compartilhamento."
        ))
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openSystemConsent()
        }
    }

    private fun openSystemConsent() {
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureConsentLauncher.launch(manager.createScreenCaptureIntent())
        } catch (e: RuntimeException) {
            VisionSession.publish(com.atlassky.app.vision.VisionSnapshot(
                message = "O dispositivo não disponibilizou o compartilhamento de tela."
            ))
        }
    }

    private fun stopVision() {
        val current = VisionSession.state.value
        if (current.phase != VisionPhase.ACTIVE && current.phase != VisionPhase.STARTING) return
        VisionSession.publish(current.copy(
            phase = VisionPhase.STOPPING,
            message = "Encerrando o compartilhamento..."
        ))
        startService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
    }
}

