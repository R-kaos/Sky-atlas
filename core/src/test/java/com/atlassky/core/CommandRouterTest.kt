package com.atlassky.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CommandRouterTest {
    @Test fun opensApplication() {
        assertEquals(AssistantCommand.OpenApplication("Chess.com"), CommandRouter.parse("abrir Chess.com"))
    }
    @Test fun recognizesScreenAnalysis() {
        assertEquals(AssistantCommand.AnalyzeScreen, CommandRouter.parse("analisar tela"))
    }
    @Test fun handlesEmptyInput() {
        assertEquals(AssistantCommand.Help, CommandRouter.parse("  "))
    }
    @Test fun searchesWeb() {
        assertEquals(AssistantCommand.SearchWeb("xadrez"), CommandRouter.parse("pesquisar xadrez"))
    }
}
