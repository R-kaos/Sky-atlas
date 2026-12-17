package com.atlassky.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.core.AssistantCommand
import com.atlassky.core.CommandRouter

private val Background = Color(0xFF101114)
private val Surface = Color(0xFF202226)
private val Accent = Color(0xFFA8BFFF)
private val Text = Color(0xFFF5F5F7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AtlasScreen() }
    }
}

@Composable
private fun AtlasScreen() {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Aguardando seu comando.") }
    var tab by remember { mutableStateOf(0) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, surface = Surface, background = Background)) {
        Column(
            Modifier.fillMaxSize().background(Background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
        ) {
            Text("atlas.", color = Accent, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Início", "Atividade", "Configurações").forEachIndexed { i, label ->
                    TextButton(onClick = { tab = i }) {
                        Text(label, color = if (tab == i) Accent else Text)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (tab) {
                    0 -> {
                        Text("Como posso ajudar?", color = Text, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("ATLAS Core 0.1 · modo local", color = Accent)
                        Spacer(Modifier.height(20.dp))
                        listOf("Analisar tela", "Buscar arquivos", "Abrir aplicativo", "Pesquisar").forEach { action ->
                            SurfaceCard(action) {
                                result = describe(CommandRouter.parse(if (action == "Abrir aplicativo") "abrir aplicativo" else if (action == "Pesquisar") "pesquisar internet" else action))
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    1 -> Text("Atividade\n\n$result", color = Text, fontSize = 18.sp)
                    else -> Text("Privacidade e acesso\n\nNenhuma permissão especial solicitada nesta versão.", color = Text, fontSize = 18.sp)
                }
            }
            Text(result, color = Accent, fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                label = { Text("Digite um comando") }, modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { result = describe(CommandRouter.parse(input)); input = "" },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enviar comando") }
        }
    }
}

@Composable
private fun SurfaceCard(title: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Surface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.padding(20.dp), color = Text, fontSize = 16.sp)
    }
}

private fun describe(command: AssistantCommand): String = when (command) {
    is AssistantCommand.OpenApplication -> "Pedido para abrir: ${command.name}. Execução ainda não implementada."
    AssistantCommand.AnalyzeScreen -> "Visão contínua ainda não implementada."
    AssistantCommand.FindFiles -> "Acesso a arquivos ainda não implementado."
    is AssistantCommand.SearchWeb -> "Pesquisa solicitada: ${command.query}. Integração ainda não implementada."
    AssistantCommand.Help -> "Experimente: abrir Chess.com, analisar tela ou pesquisar xadrez."
}
