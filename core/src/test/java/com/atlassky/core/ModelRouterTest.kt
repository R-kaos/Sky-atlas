package com.atlassky.core

import org.junit.Assert.*
import org.junit.Test
import kotlin.coroutines.*

class ModelRouterTest {
    @Test fun offlineFirst() {
        AssistantMode.entries.forEach {
            assertEquals(Route.Local(AssistantCommand.OpenApplication("Mapas")), ModelRouter.classify("Atlas, abrir Mapas", it))
            assertEquals(Route.Stop, ModelRouter.classify("parar captura", it))
            assertEquals(Route.Screen(null), ModelRouter.classify("ATLAS, o que aparece nesta tela?", it))
            assertEquals(Route.Screen("avancar"), ModelRouter.classify("Onde fica o botão Avançar?", it))
        }
    }

    @Test fun routesByMode() {
        assertEquals(Route.Review(RemoteTask.CHAT), ModelRouter.classify("olá", AssistantMode.CHAT))
        assertEquals(Route.Review(RemoteTask.PLAN), ModelRouter.classify("pode iniciar algo?", AssistantMode.COPILOT))
        assertEquals(Route.Screen(null), ModelRouter.classify("dados privados", AssistantMode.VISION))
    }

    private var now = 0L
    private val router = ProviderRouter { now }
    private val calls = mutableListOf<String>()
    private fun provider(name: String, reply: Reply) = object : ProviderAdapter {
        override val origin = name
        override val tasks = setOf(RemoteTask.CHAT)
        override suspend fun ask(task: RemoteTask, text: String) = reply
    }

    // Test adapters complete synchronously, without Android or a coroutine runtime.
    private fun ask(vararg adapters: ProviderAdapter, task: RemoteTask = RemoteTask.CHAT): Reply {
        var result: Result<Reply>? = null
        val request: suspend () -> Reply = { router.ask(task, "oi", adapters.toList()) { calls.add(it) } }
        request.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        return checkNotNull(result).getOrThrow()
    }

    @Test fun skipsQuotaAndResumesOnlyOnSubsequentRequest() {
        val first = provider("a", Reply.Failure(FailureKind.QUOTA, 60))
        val second = provider("b", Reply.Chat("ok"))
        assertEquals(Reply.Chat("ok"), ask(first, second))
        ask(first, second)
        now = 60_000
        ask(first)
        assertEquals(listOf("a","b","b","a"), calls)
    }

    @Test fun skipsDuplicatesAndIncompatibleProviders() {
        val offline = provider("a", Reply.Failure(FailureKind.TIMEOUT))
        ask(offline, offline)
        ask(offline, task = RemoteTask.PLAN)
        ask()
        assertEquals(listOf("a"), calls)
    }

    @Test fun rejectsCrossTaskResponseAndStopsOnAuthFailure() {
        val other = provider("fallback", Reply.Chat("ok"))
        val proposal = Reply.Proposal(AiPlan(AiAction.OPEN_APP, "x", ""))
        assertEquals(Reply.Failure(FailureKind.INVALID), ask(provider("a", proposal), other))
        ask(provider("b", Reply.Failure(FailureKind.DENIED)), other)
        assertEquals(listOf("a","b"), calls)
    }
}
