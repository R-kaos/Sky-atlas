package com.atlassky.core

enum class AssistantMode(val label: String) {
    CHAT("Conversar"), VISION("Visão"), COPILOT("Copiloto")
}

enum class RemoteTask(val path: String) { CHAT("chat"), PLAN("plan") }

sealed interface Route {
    data class Local(val command: AssistantCommand) : Route
    data class Screen(val target: String?) : Route
    data class Review(val task: RemoteTask) : Route
    data object Stop : Route
    data object Help : Route
}

/** Only typed/reviewed input reaches this router. Never parse OCR or generated text as intent. */
object ModelRouter {
    fun classify(input: String, mode: AssistantMode): Route {
        val message = input.trim().replace(Regex("(?i)^atlas[, ]+"), "").trim()
        val normalized = AppMatcher.normalize(message)
        if (normalized in setOf("parar", "parar captura", "parar visao", "parar tudo")) return Route.Stop
        if (normalized in setOf("", "ajuda", "o que voce faz")) return Route.Help
        val command = CommandRouter.parse(message)
        if (command != AssistantCommand.Help) return Route.Local(command)
        val locate = Regex("^(?:onde (?:esta|fica)|localiz[ae]r?|encontrar) (?:o |a )?(?:botao )?(.+)$")
            .matchEntire(normalized)?.groupValues?.get(1)
        if (mode == AssistantMode.VISION || locate != null ||
            Regex("\\b(tela|captura|botao|interface|visivel)\\b").containsMatchIn(normalized)
        ) return Route.Screen(locate)
        return Route.Review(if (mode == AssistantMode.COPILOT) RemoteTask.PLAN else RemoteTask.CHAT)
    }
}

enum class FailureKind { OFFLINE, TIMEOUT, QUOTA, UNAVAILABLE, INVALID, DENIED }

sealed interface Reply {
    data class Chat(val text: String) : Reply
    data class Proposal(val plan: AiPlan) : Reply
    data class Failure(val kind: FailureKind, val retrySeconds: Long = 0) : Reply
}

interface ProviderAdapter {
    val origin: String
    val tasks: Set<RemoteTask>
    suspend fun ask(task: RemoteTask, text: String): Reply
}

/** Session scoped. The consent list belongs to this message only. Caller serializes requests. */
class ProviderRouter(private val nowMs: () -> Long) {
    private val pausedUntil = mutableMapOf<String, Long>()

    fun waitSeconds(origin: String) = ((pausedUntil.getOrDefault(origin, 0) - nowMs() + 999) / 1000)
        .coerceAtLeast(0)

    suspend fun ask(task: RemoteTask, text: String, approved: List<ProviderAdapter>,
                    onAttempt: (String) -> Unit): Reply {
        var failure = Reply.Failure(FailureKind.UNAVAILABLE)
        for (provider in approved.distinctBy { it.origin }) {
            if (task !in provider.tasks) continue
            val remaining = waitSeconds(provider.origin)
            if (remaining > 0) {
                failure = Reply.Failure(FailureKind.QUOTA, remaining)
                continue
            }
            onAttempt(provider.origin)
            when (val result = provider.ask(task, text)) {
                is Reply.Chat -> return if (task == RemoteTask.CHAT) result else Reply.Failure(FailureKind.INVALID)
                is Reply.Proposal -> return if (task == RemoteTask.PLAN) result else Reply.Failure(FailureKind.INVALID)
                is Reply.Failure -> {
                    failure = result
                    when (result.kind) {
                        FailureKind.DENIED, FailureKind.INVALID -> return result
                        FailureKind.QUOTA -> pausedUntil[provider.origin] =
                            nowMs() + result.retrySeconds.coerceIn(1, 86400) * 1000
                        else -> Unit
                    }
                }
            }
        }
        return failure
    }
}
