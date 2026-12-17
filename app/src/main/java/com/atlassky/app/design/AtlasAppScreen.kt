package com.atlassky.app.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.app.ai.AiPlannerFeature
import com.atlassky.app.apps.AppLaunchDialogs
import com.atlassky.app.vision.ScreenCaptureService
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSession
import com.atlassky.core.*
import com.atlassky.app.ai.Review
import com.atlassky.app.voice.VoiceController
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

internal data class AtlasChatLine(val id: Int, val user: Boolean, val text: String)
internal data class AtlasSession(val title: String, val lines: List<AtlasChatLine>)
internal data class AtlasSaved(val id: Int, val text: String)

@Composable
internal fun AtlasAppScreen(
    conversation: ConversationController,
    onStartVision: () -> Unit,
    onStopVision: () -> Unit,
    onReplayIdentity: () -> Unit,
    onReplayCosmic: () -> Unit
) {
    val context = LocalContext.current
    var themeSetting by remember { mutableStateOf(AtlasPreferences.getTheme(context)) }
    var reduceMotion by remember { mutableStateOf(AtlasPreferences.reduceMotion(context)) }

    AtlasTheme(themeSetting, reduceMotion) { palette ->
        var page by rememberSaveable { mutableStateOf(AtlasSection.ATLAS) }
        var drawerOpen by remember { mutableStateOf(false) }
        var modelDialog by remember { mutableStateOf(false) }
        var clearDialog by remember { mutableStateOf(false) }
        var aboutDialog by remember { mutableStateOf(false) }
        var draft by conversation::draft
        var mode by conversation::mode
        var status by remember { mutableStateOf("") }
        var requestedApp by remember { mutableStateOf<String?>(null) }
        var aiSettingsOpen by remember { mutableStateOf(false) }
        var aiCommand by remember { mutableStateOf<Review?>(null) }
        val lines = conversation.lines
        val sessions = conversation.sessions
        val library = conversation.library
        var nextId by conversation::nextId
        val focus = LocalFocusManager.current
        val voice = remember { VoiceController(context.applicationContext) }
        DisposableEffect(voice) {
            val lifecycle = (context as LifecycleOwner).lifecycle
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) voice.stop()
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer); voice.stop() }
        }
        val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) voice.listen({ draft = listOf(draft, it).filter(String::isNotBlank).joinToString(" ") },
                { status = it })
            else status = "Microfone não autorizado. Você pode continuar por texto."
        }
        val vision by VisionSession.state.collectAsState()

        var showReading by remember { mutableStateOf(false) }
        var target by remember { mutableStateOf<String?>(null) }
        var readConsent by remember { mutableStateOf(false) }
        var captureNotice by remember { mutableStateOf(false) }
        if (captureNotice) AlertDialog(
            onDismissRequest = { captureNotice = false },
            title = { Text("Compartilhar a tela?") },
            text = { Text("Prefira compartilhar um app. O Atlas mede mudanças enquanto a visão estiver ativa. Ler em 5 s processa um quadro no aparelho com ML Kit, que pode coletar métricas técnicas. Evite telas privadas e de autenticação. Use PARAR aqui ou na notificação.") },
            confirmButton = { Button(onClick = { captureNotice = false; onStartVision() }) {
                Text("Continuar no Android")
            } },
            dismissButton = { TextButton(onClick = { captureNotice = false }) { Text("Cancelar") } }
        )
        LaunchedEffect(vision.reading, vision.phase) {
            if (vision.reading == null) showReading = false
            if (vision.phase != VisionPhase.ACTIVE) readConsent = false
        }
        if (showReading) vision.reading?.let {
            ReadingDialog(it, target, palette, { showReading = false }, onStopVision)
        }
        if (readConsent && vision.phase == VisionPhase.ACTIVE) AlertDialog(
            onDismissRequest = { readConsent = false },
            title = { Text("Ler um quadro em 5 segundos?") },
            text = { Text("Volte ao app desejado. Evite senhas, autenticação e dados privados. O ML Kit processa o texto no aparelho e pode coletar diagnósticos técnicos. A leitura expira em 45 segundos ou ao parar.") },
            confirmButton = { Button(onClick = {
                readConsent = false
                try {
                    context.startService(android.content.Intent(context, ScreenCaptureService::class.java)
                        .setAction(ScreenCaptureService.ACTION_READ))
                } catch (_: RuntimeException) {
                    status = "Não foi possível solicitar a leitura."
                }
            }) { Text("Ler em 5 s") } },
            dismissButton = { TextButton(onClick = { readConsent = false }) { Text("Cancelar") } }
        )

        fun addResponse(message: String) {
            status = ""
            lines.add(AtlasChatLine(nextId++, false, message))
        }
        fun archive() {
            if (lines.isNotEmpty()) {
                val title = lines.firstOrNull { it.user }?.text?.take(55) ?: "Conversa sem título"
                sessions.add(AtlasSession(title, lines.toList()))
            }
        }
        fun newConversation() {
            voice.stop()
            archive()
            lines.clear()
            draft = ""
            status = ""
            page = AtlasSection.ATLAS
            drawerOpen = false
        }
        fun openSession(entry: AtlasSession) {
            voice.stop()
            archive()
            lines.clear()
            sessions.remove(entry)
            draft = ""
            lines.addAll(entry.lines)
            page = AtlasSection.ATLAS
            drawerOpen = false
        }
        fun send(plan: Boolean = false) {
            val message = draft.trim()
            if (message.isBlank() || aiCommand != null || requestedApp != null) return
            focus.clearFocus()
            voice.stop()
            lines.add(AtlasChatLine(nextId++, true, message))
            draft = ""
            status = ""
            val selected = if (plan && mode != AssistantMode.VISION) AssistantMode.COPILOT else mode
            when (val route = ModelRouter.classify(message, selected)) {
                Route.Help -> addResponse("Tente “abrir Mapas”, “analisar tela” ou “parar”. Para conversar com ASTRA, configure o Worker em Ajustes.")
                Route.Stop -> {
                    onStopVision()
                    status = "Parada solicitada."
                }
                is Route.Screen -> {
                    mode = AssistantMode.VISION
                    target = route.target
                    when {
                        vision.reading != null -> showReading = true
                        vision.analyzing -> status = vision.analysis
                        vision.phase == VisionPhase.ACTIVE -> readConsent = true
                        else -> addResponse("Compartilhe a tela e escolha Ler texto. Depois, pergunte “Onde fica o botão Avançar?”")
                    }
                }
                is Route.Review -> aiCommand = Review(route.task, message)
                is Route.Local -> when (val action = route.command) {
                    is AssistantCommand.OpenApplication -> requestedApp = action.name
                    AssistantCommand.AnalyzeScreen -> {
                        mode = AssistantMode.VISION
                        if (vision.phase == VisionPhase.IDLE) captureNotice = true
                    }
                    AssistantCommand.FindFiles -> addResponse("Busca de arquivos indisponível. Nenhum arquivo foi acessado.")
                    is AssistantCommand.SearchWeb -> addResponse("Pesquisa online indisponível. Nenhuma consulta foi enviada.")
                    AssistantCommand.Help -> Unit
                }
            }
        }

        BoxWithConstraints(
            Modifier.fillMaxSize().background(palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        ) {
            val wide = maxWidth >= 760.dp
            val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            Row(Modifier.fillMaxSize()) {
                if (wide) AtlasSidebar(
                    palette, page,
                    sessions.map { it.title } + listOfNotNull(lines.firstOrNull { it.user }?.text),
                    onNavigate = { page = it },
                    onNew = ::newConversation,
                    onHistory = { page = AtlasSection.CONVERSAS }
                )
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (!keyboardVisible) AtlasHeader(wide, palette,
                        onMenu = { drawerOpen = !drawerOpen },
                        onNew = ::newConversation,
                        onModel = { modelDialog = true })
                    if (vision.phase == VisionPhase.ACTIVE ||
                        vision.phase == VisionPhase.STARTING ||
                        vision.phase == VisionPhase.STOPPING) {
                        Row(Modifier.fillMaxWidth().background(palette.raised)
                            .padding(horizontal = 14.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(if (vision.phase == VisionPhase.ACTIVE) "Observando · tela compartilhada" else vision.message, color = palette.text,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f), maxLines = 2)
                            TextButton(onClick = onStopVision, enabled = vision.phase != VisionPhase.STOPPING) {
                                Text("PARAR")
                            }
                        }
                    }
                    if (voice.activity.isNotEmpty()) Row(Modifier.fillMaxWidth().background(palette.raised)
                        .padding(horizontal = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(voice.activity, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
                        TextButton(onClick = voice::stop) { Text("Parar voz") }
                    }
                    if (page == AtlasSection.ATLAS && !keyboardVisible) {
                        AssistantControls(mode, palette, voice.activity.isEmpty()) { mode = it; status = "" }
                        when (mode) {
                            AssistantMode.CHAT -> Unit
                            AssistantMode.COPILOT -> Unit
                            AssistantMode.VISION -> if (vision.phase == VisionPhase.IDLE) {
                                TextButton(onClick = { captureNotice = true }) { Text("Compartilhar tela com autorização") }
                                Text(vision.message, color = palette.muted, fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp))
                            } else if (vision.phase == VisionPhase.ACTIVE) {
                                Row {
                                    TextButton(enabled = !vision.analyzing, onClick = { readConsent = true }) {
                                        Text("Ler texto")
                                    }
                                    if (vision.reading != null) TextButton(onClick = {
                                        target = null
                                        showReading = true
                                    }) { Text("Ver leitura") }
                                }
                                if (vision.analysis.isNotBlank()) Text(vision.analysis,
                                    Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                                    color = palette.muted, fontSize = 12.sp)
                            }
                        }
                    }
                    val arrivePx = with(LocalDensity.current) { 8.dp.roundToPx() }
                    val exitPx = with(LocalDensity.current) { 6.dp.roundToPx() }
                    AnimatedContent(
                        targetState = page,
                        transitionSpec = {
                            val duration = if (reduceMotion) 0 else 320
                            (fadeIn(tween(duration)) +
                                slideInVertically(tween(duration)) { arrivePx })
                                .togetherWith(fadeOut(tween(duration / 2)) +
                                    slideOutVertically(tween(duration / 2)) { -exitPx })
                        },
                        label = "Atlas page transition",
                        modifier = Modifier.weight(1f)
                    ) { section ->
                        when (section) {
                            AtlasSection.ATLAS -> AtlasConversationPage(
                                lines, mode, wide, palette, onSuggestion = { draft = it },
                                onSpeak = { text -> voice.speak(text) { status = it } },
                                onSave = { message ->
                                    if (library.none { it.text == message }) {
                                        library.add(AtlasSaved(nextId++, message))
                                        status = "Resposta guardada nesta sessão."
                                    }
                                })
                            AtlasSection.CONVERSAS -> AtlasHistoryPage(
                                sessions, palette, onOpen = ::openSession)
                            AtlasSection.BIBLIOTECA -> AtlasLibraryPage(
                                library, palette, onRemove = { library.remove(it) })
                            AtlasSection.AJUSTES -> AtlasSettingsPage(
                                palette = palette, theme = themeSetting,
                                onTheme = {
                                    themeSetting = it
                                    AtlasPreferences.setTheme(context, it)
                                },
                                reduceMotion = reduceMotion,
                                onMotion = {
                                    reduceMotion = it
                                    AtlasPreferences.setReduceMotion(context, it)
                                },
                                onIdentity = { if (vision.phase == VisionPhase.IDLE) onReplayIdentity() },
                                onCosmic = { if (vision.phase == VisionPhase.IDLE) onReplayCosmic() },
                                onConfigureAI = { aiSettingsOpen = true },
                                onClear = { clearDialog = true },
                                onAbout = { aboutDialog = true },
                                vision = vision,
                                onStartVision = { captureNotice = true },
                                onStopVision = onStopVision)
                        }
                    }
                    if (status.isNotBlank() && page == AtlasSection.ATLAS) {
                        Text(status, color = palette.muted, maxLines = 2,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall)
                    }
                    if (page == AtlasSection.ATLAS) AtlasComposer(
                        value = draft,
                        onValueChange = { draft = it },
                        palette = palette,
                        onSend = { send() },
                        hint = when (mode) {
                            AssistantMode.CHAT -> "Pergunte à ASTRA…"
                            AssistantMode.VISION -> "O que aparece na tela?"
                            AssistantMode.COPILOT -> "Abrir Mapas…"
                        },
                        listening = voice.activity.isNotEmpty(),
                        onVoice = { microphone.launch(android.Manifest.permission.RECORD_AUDIO) },
                        onAI = if (mode == AssistantMode.VISION) null else ({ send(plan = true) }))
                    if (!wide && !keyboardVisible) AtlasGlassDock(
                        palette, page, reduceMotion,
                        onNavigate = { page = it },
                        modifier = Modifier.padding(
                            start = 16.dp, end = 16.dp, top = 7.dp, bottom = 10.dp)
                    )
                }
            }
            BackHandler(!drawerOpen && page != AtlasSection.ATLAS) {
                page = AtlasSection.ATLAS
            }
            if (!wide) {
                AnimatedVisibility(drawerOpen,
                    enter = fadeIn(tween(if (reduceMotion) 0 else 250)),
                    exit = fadeOut(tween(if (reduceMotion) 0 else 250))) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f))
                        .clickable { drawerOpen = false })
                }
                AnimatedVisibility(drawerOpen,
                    enter = slideInHorizontally(tween(if (reduceMotion) 0 else 320)) { -it },
                    exit = slideOutHorizontally(tween(if (reduceMotion) 0 else 320)) { -it }) {
                    AtlasSidebar(palette, page, sessions.map { it.title },
                        onNavigate = { page = it; drawerOpen = false },
                        onNew = ::newConversation,
                        onHistory = { page = AtlasSection.CONVERSAS; drawerOpen = false })
                }
                BackHandler(drawerOpen) { drawerOpen = false }
            }
        }
        AppLaunchDialogs(requestedApp,
            onQueryConsumed = { requestedApp = null }, onMessage = ::addResponse)
        AiPlannerFeature(
            showConfiguration = aiSettingsOpen,
            onCloseConfiguration = { aiSettingsOpen = false },
            commandToReview = aiCommand,
            onCommandConsumed = { aiCommand = null },
            onAppProposal = { requestedApp = it },
            onStatus = ::addResponse)
        if (modelDialog) AlertDialog(
            onDismissRequest = { modelDialog = false },
            title = { Text("Modelo do Atlas") },
            text = { Text("ASTRA prioriza comandos locais. Cloudflare Free exige " +
                "configuração e consentimento. Apenas o texto revisado é enviado, sem histórico.") },
            confirmButton = { TextButton(onClick = { modelDialog = false }) { Text("Entendi") } }
        )
        if (clearDialog) AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text("Limpar dados desta sessão?") },
            text = { Text("Isso apaga conversas e biblioteca em memória, sem alterar outros apps.") },
            confirmButton = { TextButton(onClick = {
                voice.stop(); lines.clear(); sessions.clear(); library.clear(); draft = ""; status = ""; clearDialog = false
            }) { Text("Limpar") } },
            dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Cancelar") } }
        )
        if (aboutDialog) AlertDialog(
            onDismissRequest = { aboutDialog = false },
            title = { Text("Sobre o Atlas") },
            text = { Column {
                AtlasBrandMark(palette.accent, size = 64.dp)
                Text("O conhecimento em movimento.", color = palette.muted)
                Text("ATLAS SKY · Design 1.0. Gateway gratuito opcional. " +
                    "Conversas exibidas somente em memória nesta versão.")
            } },
            confirmButton = { TextButton(onClick = { aboutDialog = false }) { Text("Fechar") } }
        )
    }
}
