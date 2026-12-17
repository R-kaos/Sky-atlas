package com.atlassky.app.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.atlassky.core.AiAction
import com.atlassky.core.AiPlan
import com.atlassky.core.AiPlanPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * No automatic cloud requests. Only user-selected text goes to their configured
 * HTTPS gateway, after a per-request preview and consent dialog. Settings are
 * deliberately held only in memory, cleared when the process exits.
 */
@Composable
fun AiPlannerFeature(
    showConfiguration: Boolean,
    onCloseConfiguration: () -> Unit,
    commandToReview: String?,
    onCommandConsumed: () -> Unit,
    onAppProposal: (String) -> Unit,
    onStatus: (String) -> Unit
) {
    var gatewayOrigin by remember { mutableStateOf("") }
    var gatewayToken by remember { mutableStateOf("") }
    var commandAwaitingConsent by remember { mutableStateOf<String?>(null) }
    var proposedPlan by remember { mutableStateOf<AiPlan?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(commandToReview) {
        val incoming = commandToReview ?: return@LaunchedEffect
        commandAwaitingConsent = incoming
        onCommandConsumed()
    }

    if (showConfiguration) {
        AlertDialog(
            onDismissRequest = onCloseConfiguration,
            title = { Text("Conectar IA gratuita com segurança") },
            text = {
                Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        "Configure o endereço HTTPS do seu Cloudflare Worker no plano gratuito. " +
                        "O token abaixo protege seu gateway. Ele e a URL permanecem só na memória desta sessão."
                    )
                    OutlinedTextField(
                        value = gatewayOrigin, onValueChange = { gatewayOrigin = it.take(250) },
                        label = { Text("Gateway HTTPS (seu endereço .workers.dev)") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        value = gatewayToken, onValueChange = { gatewayToken = it.take(250) },
                        label = { Text("Token de acesso do servidor") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    Text("Não coloque chaves de APIs de IA no aplicativo. Se a cota gratuita acabar, as solicitações falharão sem cobrança automática.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (!AiPlanPolicy.isValidGatewayOrigin(gatewayOrigin)) {
                        onStatus("Configure um endereço HTTPS válido do servidor.")
                    } else if (gatewayToken.length < 32) {
                        onStatus("O token do servidor deve ter pelo menos 32 caracteres.")
                    } else {
                        onStatus("Gateway configurado em memória. Nada foi transmitido ainda.")
                        onCloseConfiguration()
                    }
                }) { Text("Salvar nesta sessão") }
            },
            dismissButton = {
                TextButton(onClick = onCloseConfiguration) { Text("Fechar") }
            }
        )
    }

    val pending = commandAwaitingConsent
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { commandAwaitingConsent = null },
            title = { Text("Enviar texto à IA?") },
            text = {
                Text("Somente esta mensagem será enviada ao servidor HTTPS configurado:\n\n" +
                    pending + "\n\nNão enviaremos tela, lista de aplicativos, arquivos ou voz.")
            },
            confirmButton = {
                Button(onClick = {
                    commandAwaitingConsent = null
                    if (!AiPlanPolicy.isValidGatewayOrigin(gatewayOrigin) || gatewayToken.length < 32) {
                        onStatus("Configure seu gateway HTTPS na aba Configurações antes de utilizar IA.")
                        return@Button
                    }
                    sending = true
                    onStatus("Solicitando apenas um plano de ação à IA...")
                    scope.launch {
                        try {
                            when (val answer = AiGateway.plan(gatewayOrigin, gatewayToken, pending)) {
                                is AiGatewayResult.Failure -> onStatus(answer.message)
                                is AiGatewayResult.Success -> when (answer.plan.action) {
                                    AiAction.NONE -> onStatus(
                                        answer.plan.reason.ifBlank { "Comando não suportado pela IA nesta versão." }
                                    )
                                    AiAction.OPEN_APP -> {
                                        proposedPlan = answer.plan
                                        onStatus("A IA propôs abrir um aplicativo. Confira antes de continuar.")
                                    }
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } finally {
                            sending = false
                        }
                    }
                }, enabled = !sending) { Text("Enviar somente texto") }
            },
            dismissButton = {
                TextButton(onClick = {
                    commandAwaitingConsent = null
                    onStatus("Envio para IA cancelado.")
                }) { Text("Cancelar") }
            }
        )
    }

    if (sending) {
        AlertDialog(
            onDismissRequest = { /* Informar estado; nenhuma ação remota é executada. */ },
            title = { Text("IA analisando comando") },
            text = { CircularProgressIndicator() },
            confirmButton = {}
        )
    }

    val proposal = proposedPlan
    if (proposal != null) {
        AlertDialog(
            onDismissRequest = { proposedPlan = null },
            title = { Text("Plano sugerido pela IA") },
            text = {
                Text(
                    "A IA sugere procurar o aplicativo:\n\n" + proposal.appName +
                    "\n\nMotivo: " + proposal.reason +
                    "\n\nEsta sugestão não executa nada. Você deverá escolher e confirmar o aplicativo antes da abertura."
                )
            },
            confirmButton = {
                Button(onClick = {
                    proposedPlan = null
                    onAppProposal(proposal.appName)
                }) { Text("Procurar aplicativo") }
            },
            dismissButton = {
                TextButton(onClick = {
                    proposedPlan = null
                    onStatus("Plano rejeitado. Nenhum aplicativo foi aberto.")
                }) { Text("Cancelar") }
            }
        )
    }
}
