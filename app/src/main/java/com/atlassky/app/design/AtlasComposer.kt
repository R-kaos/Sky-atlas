package com.atlassky.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AtlasComposer(
    value: String,
    onValueChange: (String) -> Unit,
    palette: AtlasPalette,
    onSend: () -> Unit,
    onAttachment: () -> Unit,
    onVoice: () -> Unit,
    onResearch: () -> Unit,
    onAI: () -> Unit
) {
    val enabled = value.isNotBlank()
    var toolsOpen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.fillMaxWidth().widthIn(max = 680.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(palette.surface)
                .border(1.dp, palette.line, RoundedCornerShape(21.dp))
                .padding(9.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp, max = 125.dp)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                textStyle = TextStyle(
                    color = palette.text, fontSize = 16.sp, lineHeight = 23.sp
                ),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (enabled) onSend() }),
                decorationBox = { innerField ->
                    Box {
                        if (!enabled) {
                            Text("Pergunte ao Atlas...", color = palette.muted, fontSize = 16.sp)
                        }
                        innerField()
                    }
                }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { toolsOpen = true }, modifier = Modifier.size(48.dp)) {
                    Text("+", fontSize = 25.sp, color = palette.muted)
                }
                TextButton(onClick = onResearch) {
                    Text("◎  Pesquisar", fontSize = 12.sp, color = palette.muted)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onVoice, modifier = Modifier.size(48.dp)) {
                    Text("♩", fontSize = 23.sp, color = palette.muted)
                }
                Button(
                    onClick = onSend,
                    enabled = enabled,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent, contentColor = palette.onAccent,
                        disabledContainerColor = palette.raised,
                        disabledContentColor = palette.muted
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) { Text("↑", fontSize = 22.sp) }
            }
        }
    }
    if (toolsOpen) {
        ModalBottomSheet(onDismissRequest = { toolsOpen = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Ferramentas", color = palette.text, fontSize = 21.sp)
                TextButton(onClick = { toolsOpen = false; onAI() }) {
                    Text("✦  Interpretar texto com IA", color = palette.text)
                }
                TextButton(onClick = { toolsOpen = false; onAttachment() }) {
                    Text("＋  Anexar arquivo (ainda indisponível)", color = palette.muted)
                }
                TextButton(onClick = { toolsOpen = false; onResearch() }) {
                    Text("◎  Pesquisa online (ainda indisponível)", color = palette.muted)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
