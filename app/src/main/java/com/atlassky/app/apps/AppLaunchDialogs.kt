package com.atlassky.app.apps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.atlassky.core.AppMatcher
import com.atlassky.core.LaunchableApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** All app launches require a separate, explicit confirmation. */
@Composable
fun AppLaunchDialogs(
    requestedQuery: String?,
    onQueryConsumed: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var choices by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var candidate by remember { mutableStateOf<LaunchableApp?>(null) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(requestedQuery) {
        val query = requestedQuery ?: return@LaunchedEffect
        candidate = null
        choices = emptyList()
        searching = true
        onMessage("Procurando aplicativos instalados...")
        try {
            val found = withContext(Dispatchers.IO) {
                AppMatcher.find(query, AndroidAppCatalog.discover(context.applicationContext))
            }
            when (found.size) {
                0 -> onMessage("Não encontrei um aplicativo para: " + query + ".")
                1 -> candidate = found.single()
                else -> choices = found
            }
        } catch (_: RuntimeException) {
            onMessage("Não foi possível consultar a lista de aplicativos neste dispositivo.")
        } finally {
            searching = false
            onQueryConsumed()
        }
    }

    if (searching) {
        AlertDialog(
            onDismissRequest = { /* A consulta curta encerra automaticamente. */ },
            title = { Text("Localizando aplicativo") },
            text = { CircularProgressIndicator() },
            confirmButton = {}
        )
    }

    if (choices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { choices = emptyList() },
            title = { Text("Escolha um aplicativo") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text("Encontrei mais de uma opção. Selecione a correta:")
                    Spacer(Modifier.height(8.dp))
                    choices.forEach { app ->
                        TextButton(onClick = {
                            choices = emptyList()
                            candidate = app
                        }) {
                            Column(Modifier.padding(vertical = 3.dp)) {
                                Text(app.displayName)
                                Text(app.packageName)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choices = emptyList() }) { Text("Cancelar") }
            }
        )
    }

    val chosen = candidate
    if (chosen != null) {
        AlertDialog(
            onDismissRequest = {
                candidate = null
                onMessage("Abertura cancelada.")
            },
            title = { Text("Confirmar abertura") },
            text = {
                Text("Deseja abrir " + chosen.displayName + "?\n\n" +
                    "Pacote: " + chosen.packageName +
                    "\n\nO ATLAS abrirá o aplicativo, mas não controlará seu conteúdo.")
            },
            confirmButton = {
                Button(onClick = {
                    candidate = null
                    onMessage(AndroidAppCatalog.openConfirmed(context, chosen))
                }) { Text("Abrir aplicativo") }
            },
            dismissButton = {
                TextButton(onClick = {
                    candidate = null
                    onMessage("Abertura cancelada.")
                }) { Text("Cancelar") }
            }
        )
    }
}
