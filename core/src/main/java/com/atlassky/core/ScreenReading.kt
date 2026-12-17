package com.atlassky.core

data class Label(val text: String, val x: Float, val y: Float) {
    val region: String get() {
        val vertical = if (y < .33f) "Topo" else if (y < .67f) "Meio" else "Base"
        val horizontal = if (x < .33f) "esquerda" else if (x < .67f) "centro" else "direita"
        return "$vertical · $horizontal"
    }
}

/** Untrusted data, never an app name or an instruction to execute. */
class ScreenReading private constructor(val labels: List<Label>) {
    fun find(target: String?): List<Label> {
        if (target == null) return labels
        val query = AppMatcher.normalize(target)
        if (query.isEmpty()) return emptyList()
        return labels.filter { AppMatcher.normalize(it.text).contains(query) }
    }

    companion object {
        private val sensitive = Regex("\\b(senha|password|passcode|pin|cvv|autenticacao|codigo de verificacao|entrar na conta)\\b")
        fun from(lines: List<Label>): ScreenReading? {
            if (lines.any { sensitive.containsMatchIn(AppMatcher.normalize(it.text)) }) return null
            return ScreenReading(lines.asSequence()
                .filter { it.x in 0f..1f && it.y in 0f..1f && it.text.isNotBlank() }
                .take(40).map { it.copy(text = it.text.take(120)) }.toList())
        }
    }
}
