package com.atlassky.app.ai

import com.atlassky.core.AiPlan
import com.atlassky.core.AiPlanPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

sealed interface AiGatewayResult {
    data class Success(val plan: AiPlan) : AiGatewayResult
    data class Failure(val message: String) : AiGatewayResult
}

/** HTTPS-only, stateless AI proposal transport. No secrets are persisted or logged. */
object AiGateway {
    suspend fun plan(origin: String, clientToken: String, command: String): AiGatewayResult =
        withContext(Dispatchers.IO) {
            if (!AiPlanPolicy.isValidGatewayOrigin(origin)) {
                return@withContext AiGatewayResult.Failure("Configure uma URL HTTPS válida do servidor.")
            }
            if (clientToken.length < 32) {
                return@withContext AiGatewayResult.Failure("Digite o token de acesso ao servidor (32+ caracteres).")
            }
            val text = command.trim()
            if (text.isEmpty() || text.length > 240 || text.any { it.isISOControl() }) {
                return@withContext AiGatewayResult.Failure("Comando vazio, muito longo ou inválido.")
            }

            val request = JSONObject().put("command", text).toString()
            var connection: HttpsURLConnection? = null
            try {
                val url = URL(origin.trim().trimEnd('/') + "/v1/plan")
                connection = url.openConnection() as HttpsURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 10_000
                connection.readTimeout = 25_000
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer " + clientToken)
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Accept", "application/json")
                connection.outputStream.use { it.write(request.toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                if (status == 401 || status == 403) {
                    return@withContext AiGatewayResult.Failure("Token do servidor rejeitado.")
                }
                if (status == 429) {
                    return@withContext AiGatewayResult.Failure("Limite de solicitações atingido.")
                }
                if (status != 200) {
                    return@withContext AiGatewayResult.Failure("Servidor indisponível (código " + status + ").")
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    reader.readText().take(8_193)
                }
                if (body.length > 8_192) {
                    return@withContext AiGatewayResult.Failure("Resposta da IA acima do limite.")
                }
                val json = JSONObject(body)
                val keys = json.keys().asSequence().toSet()
                if (keys != setOf("action", "app_name", "reason")) {
                    return@withContext AiGatewayResult.Failure("Servidor respondeu com um formato não autorizado.")
                }
                val plan = AiPlanPolicy.validate(
                    json.getString("action"),
                    json.getString("app_name"),
                    json.getString("reason")
                ) ?: return@withContext AiGatewayResult.Failure("A IA sugeriu uma ação não autorizada.")
                AiGatewayResult.Success(plan)
            } catch (_: Exception) {
                AiGatewayResult.Failure("Falha de conexão segura com o servidor.")
            } finally {
                connection?.disconnect()
            }
        }
}
