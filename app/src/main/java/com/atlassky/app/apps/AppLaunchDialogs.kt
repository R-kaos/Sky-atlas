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
import com.atlassky.core.ActionSafetyGate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CancellationException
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
    var confirmed by remember { mutableStateOf<LaunchableApp?>(null) }

    LaunchedEffect(confirmed) {
        val reviewed = confirmed ?: return@LaunchedEffect
        val verified = try {
            withContext(Dispatchers.IO) {
                ActionSafetyGate.revalidate(reviewed, AndroidAppCatalog.discover(context.applicationContext))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) { null }
        if (confirmed != reviewed) return@LaunchedEffect
        confirmed = null
        if (verified == null || !(context as LifecycleOwner).lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onMessage("Não foi possível revalidar a abertura. Solicite novamente.")
        } else {
            onMessage(AndroidAppCatalog.openConfirmed(context, verified))
        }
    }

    LaunchedEffect(requestedQuery) {
        val query = requestedQuery ?: return@LaunchedEffect
        candidate = null
        choices = emptyList()
        try {
            val found = withContext(Dispatchers.IO) {
                AppMatcher.find(query, AndroidAppCatalog.discover(context.applicationContext))
            }
            when (found.size) {
                0 -> onMessage("Não encontrei um aplicativo para: " + query + ".")
                1 -> candidate = found.single()
                else -> choices = found
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            onMessage("Não foi possível consultar a lista de aplicativos neste dispositivo.")
        }
        onQueryConsumed()
    }

    if (requestedQuery != null || confirmed != null) {
        val cancel = {
            confirmed = null
            onQueryConsumed()
            onMessage("Abertura cancelada.")
        }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text(if (confirmed == null) "Localizando aplicativo" else "Executando · verificando destino") },
            text = { CircularProgressIndicator() },
            confirmButton = { TextButton(onClick = cancel) { Text("Cancelar") } }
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
            title = { Text("Aguardando confirmação") },
            text = {
                Text("Deseja abrir " + chosen.displayName + "?\n\n" +
                    "Pacote: " + chosen.packageName +
                    "\n\nO ATLAS abrirá o aplicativo, mas não controlará seu conteúdo.")
            },
            confirmButton = {
                Button(onClick = {
                    candidate = null
                    confirmed = chosen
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
