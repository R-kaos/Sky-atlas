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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.app.ai.AiPlannerFeature
import com.atlassky.app.apps.AppLaunchDialogs
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSession
import com.atlassky.core.AssistantCommand
import com.atlassky.core.AtlasSection
import com.atlassky.core.CommandRouter

internal data class AtlasChatLine(val id: Int, val user: Boolean, val text: String)
internal data class AtlasSession(val title: String, val lines: List<AtlasChatLine>)
internal data class AtlasSaved(val id: Int, val text: String)

@Composable
fun AtlasAppScreen(
    onStartVision: () -> Unit,
    onStopVision: () -> Unit,
    onReplayIdentity: () -> Unit,
    onReplayCosmic: () -> Unit
) {
    val context = LocalContext.current
    var themeSetting by remember { mutableStateOf(AtlasPreferences.getTheme(context)) }
    var reduceMotion by remember { mutableStateOf(AtlasPreferences.reduceMotion(context)) }

    AtlasTheme(themeSetting, reduceMotion) { palette ->
        var page by remember { mutableStateOf(AtlasSection.ATLAS) }
        var drawerOpen by remember { mutableStateOf(false) }
        var modelDialog by remember { mutableStateOf(false) }
        var clearDialog by remember { mutableStateOf(false) }
        var aboutDialog by remember { mutableStateOf(false) }
        var draft by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("") }
        var requestedApp by remember { mutableStateOf<String?>(null) }
        var aiSettingsOpen by remember { mutableStateOf(false) }
        var aiCommand by remember { mutableStateOf<String?>(null) }
        val lines = remember { mutableStateListOf<AtlasChatLine>() }
        val sessions = remember { mutableStateListOf<AtlasSession>() }
        val library = remember { mutableStateListOf<AtlasSaved>() }
        var nextId by remember { mutableIntStateOf(1) }
        val vision by VisionSession.state.collectAsState()

        fun addResponse(message: String) {
            status = message
            lines.add(AtlasChatLine(nextId++, false, message))
        }
        fun archive() {
            if (lines.isNotEmpty()) {
                val title = lines.firstOrNull { it.user }?.text?.take(55) ?: "Conversa sem título"
                sessions.add(AtlasSession(title, lines.toList()))
            }
        }
        fun newConversation() {
            archive()
            lines.clear()
            draft = ""
            status = ""
            page = AtlasSection.ATLAS
            drawerOpen = false
        }
        fun openSession(entry: AtlasSession) {
            archive()
            lines.clear()
            lines.addAll(entry.lines)
            page = AtlasSection.ATLAS
            drawerOpen = false
        }
        fun send() {
            val message = draft.trim()
            if (message.isBlank()) return
            lines.add(AtlasChatLine(nextId++, true, message))
            draft = ""
            when (val action = CommandRouter.parse(message)) {
                is AssistantCommand.OpenApplication -> {
                    requestedApp = action.name
                    status = "Procurando o aplicativo " + action.name + "..."
                }
                AssistantCommand.AnalyzeScreen -> {
                    onStartVision()
                    addResponse("O Android solicitará autorização para compartilhar a tela.")
                }
                AssistantCommand.FindFiles -> addResponse(
                    "Busca de arquivos ainda não implementada. Nenhum arquivo foi acessado."
                )
                is AssistantCommand.SearchWeb -> addResponse(
                    "Pesquisa online ainda não integrada. Nenhuma pesquisa foi enviada."
                )
                AssistantCommand.Help -> {
                    aiCommand = message
                    status = "Revise o texto antes de enviá-lo à IA."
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
                    AtlasHeader(wide, palette,
                        onMenu = { drawerOpen = !drawerOpen },
                        onNew = ::newConversation,
                        onModel = { modelDialog = true })
                    if (vision.phase == VisionPhase.ACTIVE ||
                        vision.phase == VisionPhase.STARTING ||
                        vision.phase == VisionPhase.STOPPING) {
                        Row(Modifier.fillMaxWidth().background(palette.raised)
                            .padding(horizontal = 14.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("◉ " + vision.message, color = palette.text,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f), maxLines = 2)
                            TextButton(onClick = onStopVision) { Text("Parar captura") }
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
                                lines, wide, palette, onSuggestion = { draft = it },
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
                                onIdentity = onReplayIdentity,
                                onCosmic = onReplayCosmic,
                                onConfigureAI = { aiSettingsOpen = true },
                                onClear = { clearDialog = true },
                                onAbout = { aboutDialog = true },
                                vision = vision,
                                onStartVision = onStartVision,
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
                        onSend = ::send,
                        onAttachment = {
                            status = "Anexos ainda indisponíveis; nenhum arquivo foi enviado."
                        },
                        onVoice = {
                            status = "Voz ainda indisponível; nenhum microfone foi ativado."
                        },
                        onResearch = {
                            status = "Pesquisa online ainda indisponível. Nenhuma consulta foi enviada."
                        },
                        onAI = {
                            val message = draft.trim()
                            if (message.isBlank()) status = "Digite um comando antes de consultar a IA."
                            else {
                                lines.add(AtlasChatLine(nextId++, true, message))
                                aiCommand = message
                                draft = ""
                            }
                        })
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
            text = { Text("Atlas Auto: comandos conhecidos são locais. Cloudflare Free exige " +
                "configuração e consentimento. Nenhum outro modelo está conectado.") },
            confirmButton = { TextButton(onClick = { modelDialog = false }) { Text("Entendi") } }
        )
        if (clearDialog) AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text("Limpar dados desta sessão?") },
            text = { Text("Isso apaga conversas e biblioteca em memória, sem alterar outros apps.") },
            confirmButton = { TextButton(onClick = {
                lines.clear(); sessions.clear(); library.clear(); draft = ""; clearDialog = false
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
