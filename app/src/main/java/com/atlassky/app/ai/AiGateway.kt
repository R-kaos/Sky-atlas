package com.atlassky.app.ai

import com.atlassky.core.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume

/** One approved HTTPS origin, never a provider key. No storage, redirects or retries. */
internal class AiGateway(override val origin: String, private val token: String) : ProviderAdapter {
    override val tasks = RemoteTask.entries.toSet()

    override suspend fun ask(task: RemoteTask, text: String): Reply {
        if (!AiPlanPolicy.isValidGatewayOrigin(origin) || token.length !in 32..250 ||
            token.any { it.code !in 33..126 } || !validMessage(task, text)
        ) return Reply.Failure(FailureKind.INVALID)
        return withTimeoutOrNull(20_000) {
            withContext(Dispatchers.IO) {
                suspendCancellableCoroutine { continuation ->
                    val connection = URL("$origin/v1/${task.path}").openConnection() as HttpsURLConnection
                    continuation.invokeOnCancellation {
                        // disconnect can block on some Android versions. Never do it on the UI thread.
                        Dispatchers.IO.dispatch(continuation.context, Runnable { connection.disconnect() })
                    }
                    try {
                        if (continuation.isActive) continuation.resume(exchange(connection, task, text))
                    } catch (_: SocketTimeoutException) {
                        continuation.resume(Reply.Failure(FailureKind.TIMEOUT))
                    } catch (_: java.io.IOException) {
                        continuation.resume(Reply.Failure(FailureKind.OFFLINE))
                    } catch (_: Exception) {
                        continuation.resume(Reply.Failure(FailureKind.INVALID))
                    } finally {
                        connection.disconnect()
                    }
                }
            }
        } ?: Reply.Failure(FailureKind.TIMEOUT)
    }

    private fun exchange(connection: HttpsURLConnection, task: RemoteTask, text: String): Reply {
        val bytes = JSONObject().put("command", text).toString().toByteArray()
        connection.apply {
            requestMethod = "POST"
            connectTimeout = 6_000
            readTimeout = 13_000
            instanceFollowRedirects = false
            useCaches = false
            doOutput = true
            setFixedLengthStreamingMode(bytes.size)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json")
            outputStream.use { it.write(bytes) }
        }
        when (connection.responseCode) {
            200 -> Unit
            401, 403 -> return Reply.Failure(FailureKind.DENIED)
            429 -> return Reply.Failure(FailureKind.QUOTA,
                connection.getHeaderField("Retry-After")?.toLongOrNull()?.coerceIn(1, 86400) ?: 60)
            in 500..599 -> return Reply.Failure(FailureKind.UNAVAILABLE)
            else -> return Reply.Failure(FailureKind.INVALID)
        }
        val buffer = CharArray(8193)
        var size = 0
        connection.inputStream.bufferedReader().use { reader ->
            while (size < buffer.size) {
                val count = reader.read(buffer, size, buffer.size - size)
                if (count == -1) break
                size += count
            }
        }
        val invalid = Reply.Failure(FailureKind.INVALID)
        if (size == buffer.size) return invalid
        val json = JSONObject(String(buffer, 0, size))
        val keys = json.keys().asSequence().toSet()
        if (keys.any { json.get(it) !is String }) return invalid
        if (task == RemoteTask.CHAT) {
            if (keys != setOf("answer")) return invalid
            val answer = json.getString("answer").trim()
            if (answer.length !in 1..4000 || answer.any { it.isISOControl() && it !in "\r\n\t" }) return invalid
            return Reply.Chat(answer)
        }
        if (keys != setOf("action", "app_name", "reason")) return invalid
        return Reply.Proposal(AiPlanPolicy.validate(
            json.getString("action"), json.getString("app_name"), json.getString("reason")
        ) ?: return invalid)
    }

    companion object {
        fun validMessage(task: RemoteTask, text: String) = text.isNotBlank() &&
            text.length <= (if (task == RemoteTask.CHAT) 1800 else 240) &&
            text.none { it.isISOControl() && (task == RemoteTask.PLAN || it !in "\r\n\t") }
    }
}
