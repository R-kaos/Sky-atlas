package com.atlassky.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.atlassky.core.ScreenReading

@Composable
internal fun ReadingDialog(reading: ScreenReading, target: String?, palette: AtlasPalette,
                          dismiss: () -> Unit, stop: () -> Unit) {
    val labels = reading.find(target)
    AlertDialog(onDismissRequest = dismiss,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(if (target == null) "Texto do último quadro" else "Localizar “$target”") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Posições aproximadas no quadro lido. A tela pode ter mudado. Um rótulo pode não ser um botão.")
                if (labels.isEmpty()) Text("Não encontrei esse texto no quadro.")
                labels.forEach {
                    Column(Modifier.fillMaxWidth().background(palette.raised, RoundedCornerShape(12.dp)).padding(12.dp)) {
                        Text(it.region, color = palette.accent, style = MaterialTheme.typography.labelMedium)
                        Text(it.text)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Fechar") } },
        dismissButton = { TextButton(onClick = { dismiss(); stop() }) { Text("PARAR") } })
}
