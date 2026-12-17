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
    @Test fun recognizesNaturalLanguageOpenCommand() {
        assertEquals(AssistantCommand.OpenApplication("Chess.com"), CommandRouter.parse("abra o Chess.com"))
        assertEquals(AssistantCommand.OpenApplication("YouTube"), CommandRouter.parse("abre o YouTube"))
    }
    @Test fun incompleteOpenCommandDoesNotLaunch() {
        assertEquals(AssistantCommand.Help, CommandRouter.parse("abrir"))
        assertEquals(AssistantCommand.Help, CommandRouter.parse("abrir app"))
    }
    @Test fun searchesWeb() {
        assertEquals(AssistantCommand.SearchWeb("xadrez"), CommandRouter.parse("pesquisar xadrez"))
    }
}
