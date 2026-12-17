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
            var showIntro by remember { mutableStateOf(firstLaunch) }
            if (showIntro) {
                AtlasIntro(onFinished = { showIntro = false })
            } else {
                AtlasScreen(
                    onStartVision = ::requestVision,
                    onStopVision = ::stopVision
                )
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

@Composable
private fun AtlasScreen(onStartVision: () -> Unit, onStopVision: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Aguardando seu comando.") }
    var tab by remember { mutableIntStateOf(0) }
    var requestedApp by remember { mutableStateOf<String?>(null) }
    var aiSettingsOpen by remember { mutableStateOf(false) }
    var aiCommandToReview by remember { mutableStateOf<String?>(null) }
    val vision by VisionSession.state.collectAsState()

    fun handleCommand(command: AssistantCommand) {
        when (command) {
            AssistantCommand.AnalyzeScreen -> {
                onStartVision()
                result = "Abra a solicitação do Android e autorize apenas a tela desejada."
            }
            is AssistantCommand.OpenApplication -> {
                requestedApp = command.name
                result = "Localizando o aplicativo " + command.name + "..."
            }
            else -> result = describe(command)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Accent, surface = SurfaceColor, background = Background
    )) {
        Column(Modifier.fillMaxSize().background(Background)
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_atlas_foreground),
                    contentDescription = "Logotipo orbital ATLAS SKY",
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("ATLAS SKY", color = Accent, fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Início", "Atividade", "Configurações").forEachIndexed { i, label ->
                    TextButton(onClick = { tab = i }) {
                        Text(label, color = if (tab == i) Accent else TextColor)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (tab) {
                    0 -> {
                        Text("Como posso ajudar?", color = TextColor,
                            fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("ATLAS SKY 0.5 · abertura cinematográfica", color = Accent)
                        Spacer(Modifier.height(14.dp))
                        Text("Visão da tela", color = TextColor,
                            fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(vision.message, color = Accent, fontSize = 14.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("Quadros analisados: " + vision.framesAnalyzed +
                            " · Quadros com alterações: " + vision.framesWithChanges,
                            color = TextColor, fontSize = 13.sp)
                        Text("Alteração no último quadro: " + vision.changedPixelsPercent + "%",
                            color = TextColor, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        if (vision.phase == VisionPhase.IDLE) {
                            Button(onClick = onStartVision, modifier = Modifier.fillMaxWidth()) {
                                Text("Iniciar visão contínua")
                            }
                        } else {
                            Text("Estado: " + vision.phase.name, color = Accent)
                        }
                        if (vision.phase == VisionPhase.ACTIVE ||
                            vision.phase == VisionPhase.STARTING
                        ) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = onStopVision, modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9D4343))) {
                                Text("PARAR CAPTURA")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Captura contínua autorizada pelo Android. A análise mede apenas " +
                            "alterações de imagem em memória; não reconhece objetos nem envia vídeo à IA.",
                            color = TextColor, fontSize = 12.sp)
                        Spacer(Modifier.height(20.dp))
                        listOf("Analisar tela", "Buscar arquivos", "Abrir aplicativo", "Pesquisar").forEach { action ->
                            SurfaceCard(action) {
                                when (action) {
                                    "Abrir aplicativo" -> {
                                        input = "abrir "
                                        result = "Digite o nome do aplicativo, por exemplo: abrir Chess.com."
                                    }
                                    "Pesquisar" -> {
                                        input = "pesquisar "
                                        result = "Digite o assunto que deseja pesquisar."
                                    }
                                    else -> handleCommand(CommandRouter.parse(action))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    1 -> {
                        Text("Atividade", color = TextColor, fontSize = 23.sp)
                        Spacer(Modifier.height(14.dp))
                        Text("Quadros analisados nesta sessão: " + vision.framesAnalyzed,
                            color = TextColor)
                        Text(result, color = Accent)
                    }
                    else -> {
                        Text("Privacidade e acesso", color = TextColor, fontSize = 23.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("A visão só começa após consentimento explícito do Android.",
                            color = TextColor)
                        Spacer(Modifier.height(10.dp))
                        Text("A IA recebe somente o texto explicitamente autorizado. " +
                            "A captura de tela continua sendo local; quadros e nomes de apps instalados " +
                            "não são enviados ao servidor.",
                            color = TextColor)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { aiSettingsOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Configurar servidor de IA (HTTPS)") }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "A URL e o token de acesso ficam apenas na memória desta sessão. " +
                            "A chave da OpenAI nunca deve ser colocada no aplicativo.",
                            color = TextColor, fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(result, color = Accent, fontSize = 13.sp)
            OutlinedTextField(value = input, onValueChange = { input = it },
                label = { Text("Digite um comando") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val text = input.trim()
                if (text.isBlank()) {
                    result = "Escreva um comando primeiro."
                } else {
                    val parsed = CommandRouter.parse(text)
                    if (parsed == AssistantCommand.Help) {
                        aiCommandToReview = text
                    } else {
                        handleCommand(parsed)
                    }
                }
                input = ""
            }, modifier = Modifier.fillMaxWidth()) { Text("Enviar comando") }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = {
                if (input.isBlank()) {
                    result = "Escreva um comando para a IA interpretar."
                } else {
                    aiCommandToReview = input.trim()
                    input = ""
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Interpretar com IA (envio autorizado)")
            }
        }
        AppLaunchDialogs(
            requestedQuery = requestedApp,
            onQueryConsumed = { requestedApp = null },
            onMessage = { result = it }
        )
        AiPlannerFeature(
            showConfiguration = aiSettingsOpen,
            onCloseConfiguration = { aiSettingsOpen = false },
            commandToReview = aiCommandToReview,
            onCommandConsumed = { aiCommandToReview = null },
            onAppProposal = { requestedApp = it },
            onStatus = { result = it }
        )
    }
}

@Composable
private fun SurfaceCard(title: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = SurfaceColor,
        shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.padding(18.dp), color = TextColor, fontSize = 16.sp)
    }
}

private fun describe(command: AssistantCommand): String = when (command) {
    is AssistantCommand.OpenApplication -> "Aguardando confirmação para abrir: " + command.name
    AssistantCommand.AnalyzeScreen -> "Solicitando a visão autorizada..."
    AssistantCommand.FindFiles -> "Acesso a arquivos ainda não implementado."
    is AssistantCommand.SearchWeb -> "Pesquisa: " + command.query +
        ". Integração ainda não implementada."
    AssistantCommand.Help -> "Escreva um pedido natural para a IA ou configure o servidor."
}
