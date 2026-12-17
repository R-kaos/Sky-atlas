package com.atlassky.app.ai

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.atlassky.core.*
import kotlinx.coroutines.*

internal data class Review(val task: RemoteTask, val text: String)

private class Endpoint {
    var address by mutableStateOf("")
    var token by mutableStateOf("")
    fun adapter(): AiGateway? {
        if (!AiPlanPolicy.isValidGatewayOrigin(address) ||
            token.length !in 32..250 || token.any { it.code !in 33..126 }) return null
        return AiGateway(address.trim().trimEnd('/').lowercase(), token)
    }
}

@Composable
private fun EndpointFields(label: String, endpoint: Endpoint) {
    Text(label)
    OutlinedTextField(endpoint.address, { endpoint.address = it.take(250) },
        label = { Text("Origem HTTPS do Worker") }, singleLine = true)
    OutlinedTextField(endpoint.token, { endpoint.token = it.take(250) },
        label = { Text("Token de acesso (32+ caracteres)") },
        visualTransformation = PasswordVisualTransformation(), singleLine = true)
    Spacer(Modifier.height(12.dp))
}

@Composable
internal fun AiPlannerFeature(
    showConfiguration: Boolean,
    onCloseConfiguration: () -> Unit,
    commandToReview: Review?,
    onCommandConsumed: () -> Unit,
    onAppProposal: (String) -> Unit,
    onStatus: (String) -> Unit
) {
    val router = remember { ProviderRouter(SystemClock::elapsedRealtime) }
    var configured by remember { mutableStateOf(emptyList<AiGateway>()) }
    var proposedPlan by remember { mutableStateOf<AiPlan?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var diagnostic by remember { mutableStateOf("Sem solicitações nesta sessão.") }
    val scope = rememberCoroutineScope()
    val secure = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)

    if (showConfiguration) {
        val primary = remember { Endpoint() }
        val backup = remember { Endpoint() }
        var error by remember { mutableStateOf("") }
        AlertDialog(
            properties = secure,
            onDismissRequest = onCloseConfiguration,
            title = { Text("ASTRA · Cloudflare Free") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(diagnostic)
                    configured.forEach { Text("${it.origin} · pausa ${router.waitSeconds(it.origin)} s") }
                    Text("Use apenas gateways próprios sem faturamento. O Atlas não verifica seu plano. A configuração substitui a anterior e fica em memória até a recriação da tela.")
                    EndpointFields("Principal", primary)
                    EndpointFields("Reserva opcional · mesma API", backup)
                    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                    if (configured.isNotEmpty()) TextButton(onClick = {
                        configured = emptyList()
                        diagnostic = "Desconectado."
                        onCloseConfiguration()
                    }) { Text("Desconectar") }
                }
            },
            confirmButton = { Button(onClick = {
                val first = primary.adapter()
                val second = backup.adapter()
                if (first == null || ((backup.address.isNotBlank() || backup.token.isNotBlank()) &&
                    (second == null || second.origin == first.origin))) {
                    error = "Confira as origens HTTPS distintas e os tokens de acesso."
                } else {
                    configured = listOfNotNull(first, second)
                    diagnostic = "Configuração salva, conexão ainda não testada."
                    onCloseConfiguration()
                }
            }) { Text("Salvar nesta sessão") } },
            dismissButton = { TextButton(onClick = onCloseConfiguration) { Text("Fechar") } }
        )
    }

    val pending = commandToReview
    if (pending != null) {
        var allowBackup by remember(pending) { mutableStateOf(false) }
        val error = when {
            configured.isEmpty() -> "IA indisponível. Configure o Worker em Ajustes. Os comandos locais continuam disponíveis."
            !AiGateway.validMessage(pending.task, pending.text) ->
                "Texto inválido. Use até 1.800 caracteres para conversar ou 240 em uma linha para planejar."
            else -> null
        }
        if (error != null) {
            LaunchedEffect(pending) { onCommandConsumed(); onStatus(error) }
        } else {
            val cancel = { onCommandConsumed(); onStatus("Envio cancelado.") }
            AlertDialog(
                properties = secure,
                onDismissRequest = cancel,
                title = { Text(if (pending.task == RemoteTask.CHAT) "Conversar com ASTRA?" else "Solicitar plano à ASTRA?") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("Somente este texto será enviado a ${configured.first().origin} e ao Workers AI. Não inclua dados sensíveis.\n")
                        Text(pending.text)
                        if (configured.size > 1) Row {
                            Checkbox(allowBackup, { allowBackup = it })
                            Text("Se indisponível, autorizo reenviar esta mensagem a ${configured.last().origin}.")
                        }
                    }
                },
                confirmButton = { Button(enabled = job == null, onClick = {
                    if (job != null) return@Button
                    val approved = configured.take(if (allowBackup) 2 else 1)
                    onCommandConsumed()
                    job = scope.launch(start = CoroutineStart.LAZY) {
                        val start = SystemClock.elapsedRealtime()
                        val attempts = mutableListOf<String>()
                        try {
                            val result = router.ask(pending.task, pending.text, approved) {
                                attempts.add(it)
                                diagnostic = "Consultando $it"
                            }
                            ensureActive()
                            val elapsed = SystemClock.elapsedRealtime() - start
                            diagnostic = attempts.joinToString(" → ").ifEmpty { "Em pausa" } +
                                " · $elapsed ms · " + if (result is Reply.Failure) result.kind.name else "OK"
                            when (result) {
                                is Reply.Chat -> onStatus(result.text)
                                is Reply.Proposal -> if (result.plan.action == AiAction.OPEN_APP)
                                    proposedPlan = result.plan
                                else onStatus(result.plan.reason.ifBlank { "Nenhuma ação sugerida." })
                                is Reply.Failure -> onStatus(when (result.kind) {
                                    FailureKind.QUOTA -> "Limite atingido. Tente em ${result.retrySeconds} s."
                                    FailureKind.DENIED -> "Acesso ao gateway recusado."
                                    FailureKind.INVALID -> "Solicitação ou resposta inválida."
                                    FailureKind.TIMEOUT -> "Tempo de espera esgotado."
                                    else -> "IA indisponível. Os comandos locais continuam disponíveis."
                                })
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            diagnostic = "Falha de conexão."
                            onStatus("IA indisponível. Use os comandos locais.")
                        } finally {
                            job = null
                        }
                    }
                    job?.start()
                }) { Text("Enviar somente texto") } },
                dismissButton = { TextButton(onClick = cancel) { Text("Cancelar") } }
            )
        }
    }
    job?.let { request ->
        val cancel = {
            request.cancel()
            job = null
            diagnostic = "Espera cancelada."
            onStatus("Consulta interrompida. O servidor pode já ter recebido o texto.")
        }
        AlertDialog(onDismissRequest = cancel, title = { Text("ASTRA · Pensando") },
            text = { Column { LinearProgressIndicator(); Text(diagnostic) } },
            confirmButton = { TextButton(onClick = cancel) { Text("Cancelar") } })
    }
    proposedPlan?.let { plan ->
        val reject = { proposedPlan = null; onStatus("Proposta rejeitada.") }
        AlertDialog(onDismissRequest = reject, title = { Text("Proposta · aguardando confirmação") },
            text = { Text("Procurar ${plan.appName}?\n\n${plan.reason}\n\nA abertura exige outra confirmação.") },
            confirmButton = { Button(onClick = {
                proposedPlan = null
                onAppProposal(plan.appName)
            }) { Text("Procurar aplicativo") } },
            dismissButton = { TextButton(onClick = reject) { Text("Cancelar") } })
    }
}
