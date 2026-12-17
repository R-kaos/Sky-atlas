package com.atlassky.core

sealed interface AssistantCommand {
    data class OpenApplication(val name: String) : AssistantCommand
    data object AnalyzeScreen : AssistantCommand
    data object FindFiles : AssistantCommand
    data class SearchWeb(val query: String) : AssistantCommand
    data object Help : AssistantCommand
}

object CommandRouter {
    fun parse(input: String): AssistantCommand {
        val normalized = input.trim()
        if (normalized.isBlank()) return AssistantCommand.Help
        val lower = normalized.lowercase()
        return when {
            lower == "analisar tela" || lower == "analise a tela" -> AssistantCommand.AnalyzeScreen
            lower == "buscar arquivos" || lower == "procurar arquivos" -> AssistantCommand.FindFiles
            lower.startsWith("abrir ") && normalized.length > 6 ->
                AssistantCommand.OpenApplication(normalized.substring(6).trim())
            lower.startsWith("pesquisar ") && normalized.length > 10 ->
                AssistantCommand.SearchWeb(normalized.substring(10).trim())
            else -> AssistantCommand.Help
        }
    }
}
