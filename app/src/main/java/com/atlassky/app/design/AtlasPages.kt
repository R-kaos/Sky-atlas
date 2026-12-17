package com.atlassky.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.core.AssistantMode
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSnapshot

@Composable
internal fun AtlasConversationPage(
    lines: List<AtlasChatLine>,
    mode: AssistantMode,
    wide: Boolean,
    palette: AtlasPalette,
    onSuggestion: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onSave: (String) -> Unit
) {
    if (lines.isEmpty() && mode != AssistantMode.CHAT) {
        val vision = mode == AssistantMode.VISION
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)) {
            AtlasBrandMark(palette.accent, size = 46.dp)
            Text(if (vision) "Leia a tela" else "Um passo de cada vez", fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold, color = palette.text)
            Text(if (vision) "Compartilhe um app. Na notificação, escolha Ler em 5 s, feche o painel e volte aqui para ver os textos. Evite telas privadas."
                else "Peça para abrir um app ou localizar um texto. Confira o destino antes de confirmar. Os toques dentro do app ficam com você.",
                color = palette.muted, lineHeight = 22.sp)
            Suggestion("↗", if (vision) "O que aparece na tela?" else "Abrir Mapas",
                if (vision) "O que aparece na tela?" else "Abrir Mapas",
                palette, Modifier.fillMaxWidth(), onSuggestion)
            Suggestion("⌖", "Localizar um rótulo", "Onde fica o botão Avançar?",
                palette, Modifier.fillMaxWidth(), onSuggestion)
        }
    } else if (lines.isEmpty()) {
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = if (wide) 36.dp else 20.dp)) {
            Column(
                modifier = Modifier.align(Alignment.Center)
                    .widthIn(max = 680.dp).fillMaxWidth().padding(vertical = 22.dp)
            ) {
                AtlasBrandMark(palette.accent, size = if (wide) 82.dp else 66.dp)
                Spacer(Modifier.height(25.dp))
                Text("SEU ESPAÇO PARA EXPLORAR",
                    color = palette.accent, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(14.dp))
                Text("O que vamos\ndescobrir hoje?",
                    color = palette.text, fontSize = if (wide) 54.sp else 38.sp,
                    lineHeight = if (wide) 55.sp else 42.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.8).sp)
                Spacer(Modifier.height(16.dp))
                Text("Uma ideia, uma pergunta ou um novo caminho.\nComece por onde quiser.",
                    color = palette.muted, fontSize = if (wide) 16.sp else 14.sp,
                    lineHeight = 23.sp)
                Spacer(Modifier.height(25.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Suggestion("✧", "Aprender algo novo",
                        "Explique um conceito difícil de forma simples.",
                        palette, Modifier.weight(1f), onSuggestion)
                    Suggestion("♧", "Desenvolver uma ideia",
                        "Ajude-me a transformar uma ideia em um projeto.",
                        palette, Modifier.weight(1f), onSuggestion)
                    if (wide) Suggestion("☷", "Organizar meu dia",
                        "Ajude-me a organizar minha semana.",
                        palette, Modifier.weight(1f), onSuggestion)
                }
            }
        }
    } else {
        val scroll = rememberLazyListState()
        LaunchedEffect(lines.size) {
            if (lines.isNotEmpty()) scroll.scrollToItem(lines.lastIndex)
        }
        LazyColumn(
            state = scroll, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (wide) 36.dp else 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(23.dp)
        ) {
            items(lines, key = { it.id }) { line ->
                if (line.user) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(line.text, color = palette.text, fontSize = 15.sp,
                            lineHeight = 23.sp,
                            modifier = Modifier.fillMaxWidth(.84f)
                                .clip(RoundedCornerShape(17.dp, 17.dp, 5.dp, 17.dp))
                                .background(palette.raised).padding(15.dp))
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AtlasBrandMark(palette.accent, size = 30.dp)
                        Column(Modifier.weight(1f)) {
                            Text(line.text, color = palette.text,
                                fontSize = 15.sp, lineHeight = 24.sp)
                            Row {
                                TextButton(onClick = { onSpeak(line.text) }) { Text("Ouvir") }
                                TextButton(onClick = { onSave(line.text) }) { Text("Guardar") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Suggestion(
    glyph: String, title: String, prompt: String,
    palette: AtlasPalette, modifier: Modifier,
    onClick: (String) -> Unit
) {
    Column(
        modifier = modifier.heightIn(min = 86.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(palette.surface)
            .border(1.dp, palette.line, RoundedCornerShape(15.dp))
            .clickable { onClick(prompt) }.padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(glyph, fontSize = 20.sp, color = palette.accent)
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 13.sp, lineHeight = 18.sp,
            color = palette.text, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun AtlasHistoryPage(
    sessions: List<AtlasSession>,
    palette: AtlasPalette,
    onOpen: (AtlasSession) -> Unit
) {
    var query by remember { mutableStateOf("") }
    AtlasPage(palette, "Seu percurso", "Conversas",
        "Retome ideias desta sessão. Não há sincronização nem histórico permanente.") {
        OutlinedTextField(query, onValueChange = { query = it },
            label = { Text("Buscar conversas") },
            shape = RoundedCornerShape(13.dp),
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(20.dp))
        val matches = sessions.filter { it.title.contains(query, ignoreCase = true) }
        if (matches.isEmpty()) EmptyPanel(
            if (sessions.isEmpty()) "Suas conversas aparecerão aqui depois que iniciar outra."
            else "Nenhuma conversa encontrada.",
            palette)
        else matches.reversed().forEach { entry ->
            AtlasListRow(entry.title,
                "Conversa local · " + entry.lines.size + " mensagens",
                palette) { onOpen(entry) }
        }
    }
}

@Composable
internal fun AtlasLibraryPage(
    entries: List<AtlasSaved>, palette: AtlasPalette,
    onRemove: (AtlasSaved) -> Unit
) {
    var pending by remember { mutableStateOf<AtlasSaved?>(null) }
    AtlasPage(palette, "Seu acervo", "Biblioteca",
        "Respostas guardadas deliberadamente, apenas nesta sessão.") {
        if (entries.isEmpty()) EmptyPanel(
            "A biblioteca está vazia. Use Guardar na biblioteca em uma resposta.", palette
        ) else entries.forEach { entry ->
            AtlasListRow(entry.text.take(100), "Resposta da sessão · toque para remover",
                palette) { pending = entry }
        }
    }
    pending?.let { selected ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Remover da biblioteca?") },
            text = { Text(selected.text) },
            confirmButton = { TextButton(onClick = {
                onRemove(selected); pending = null
            }) { Text("Remover") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
internal fun AtlasSettingsPage(
    palette: AtlasPalette,
    theme: AtlasThemeSetting,
    onTheme: (AtlasThemeSetting) -> Unit,
    reduceMotion: Boolean,
    onMotion: (Boolean) -> Unit,
    onIdentity: () -> Unit,
    onCosmic: () -> Unit,
    onConfigureAI: () -> Unit,
    onClear: () -> Unit,
    onAbout: () -> Unit,
    vision: VisionSnapshot,
    onStartVision: () -> Unit,
    onStopVision: () -> Unit
) {
    AtlasPage(palette, "Atlas, do seu jeito", "Configurações",
        "Personalize sua experiência e controle seus dados.") {
        SectionHeading("Aparência", palette)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tema", color = palette.text, fontSize = 14.sp,
                modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(palette.raised).padding(3.dp)
            ) {
                listOf(
                    AtlasThemeSetting.LIGHT to "Claro",
                    AtlasThemeSetting.DARK to "Escuro",
                    AtlasThemeSetting.SYSTEM to "Auto"
                ).forEach { (choice, label) ->
                    TextButton(
                        onClick = { onTheme(choice) },
                        modifier = Modifier.clip(RoundedCornerShape(9.dp))
                            .background(if (choice == theme) palette.surface else Color.Transparent)
                    ) {
                        Text(label, fontSize = 12.sp,
                            color = if (choice == theme) palette.text else palette.muted)
                    }
                }
            }
        }
        AtlasPreferenceToggle(
            title = "Reduzir movimento",
            description = "Menos animações e transições.",
            checked = reduceMotion,
            palette = palette,
            onCheckedChange = onMotion
        )
        if (vision.phase == VisionPhase.IDLE) {
            AtlasListRow("Rever abertura Atlas",
            "Traços vetoriais e transição de identidade.", palette, onIdentity)
        AtlasListRow("Rever Cosmic Genesis",
            "Abertura cósmica anterior, preservada.", palette, onCosmic)
        }
        SectionHeading("Assistente", palette)
        AtlasListRow("ASTRA · Diagnóstico",
            "Destinos, latência e limites desta sessão.",
            palette, onConfigureAI)
        AtlasListRow("Configurar IA gratuita",
            "Gateway HTTPS com autenticação e confirmação por comando.",
            palette, onConfigureAI)
        SectionHeading("Visão da tela", palette)
        Text(vision.message, fontSize = 13.sp, color = palette.muted)
        Text("Quadros: " + vision.framesAnalyzed +
            " · Alteração: " + vision.changedPixelsPercent + "%",
            fontSize = 12.sp, color = palette.muted)
        if (vision.latencyMs > 0) Text("Último OCR · ${vision.latencyMs} ms · heap Java ${vision.heapMb} MiB",
            fontSize = 12.sp, color = palette.muted)
        Spacer(Modifier.height(10.dp))
        if (vision.phase == VisionPhase.IDLE) {
            Button(onClick = onStartVision) { Text("Iniciar visão autorizada") }
        } else {
            OutlinedButton(onClick = onStopVision) { Text("Parar captura") }
        }
        Text("Consentimento Android obrigatório. Ler em 5 s na notificação inicia OCR local com ML Kit. Evite telas sensíveis.",
            color = palette.muted, fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp))
        SectionHeading("Privacidade e dados", palette)
        AtlasListRow("Limpar dados desta sessão",
            "Apaga conversas e itens guardados apenas em memória.", palette, onClear)
        AtlasListRow("Sobre o Atlas",
            "Identidade e versão do aplicativo.", palette, onAbout)
    }
}

@Composable
private fun AtlasPage(
    palette: AtlasPalette,
    eyebrow: String, title: String, description: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Text(eyebrow.uppercase(), color = palette.accent, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        Text(title, color = palette.text, fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = (-1.2).sp,
            modifier = Modifier.padding(top = 10.dp))
        Text(description, color = palette.muted,
            fontSize = 14.sp, lineHeight = 22.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 17.dp))
        content()
    }
}

@Composable
private fun SectionHeading(text: String, palette: AtlasPalette) {
    Text(text.uppercase(), color = palette.muted, fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
}

@Composable
private fun EmptyPanel(text: String, palette: AtlasPalette) {
    Text(text, color = palette.muted, fontSize = 14.sp, lineHeight = 22.sp,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(palette.surface).padding(20.dp))
}

@Composable
private fun AtlasListRow(
    title: String, description: String,
    palette: AtlasPalette, onClick: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 15.dp)
    ) {
        Text(title, color = palette.text, fontSize = 14.sp,
            fontWeight = FontWeight.Medium, maxLines = 3,
            overflow = TextOverflow.Ellipsis)
        Text(description, color = palette.muted, fontSize = 12.sp,
            lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp))
    }
    HorizontalDivider(color = palette.line)
}
