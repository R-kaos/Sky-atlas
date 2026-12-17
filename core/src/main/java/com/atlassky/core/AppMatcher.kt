package com.atlassky.core

import java.text.Normalizer
import java.util.Locale

data class LaunchableApp(
    val packageName: String,
    val activityClassName: String,
    val displayName: String
)

/** Local matching only. The Android UI must confirm the target before opening it. */
object AppMatcher {
    fun find(query: String, apps: List<LaunchableApp>): List<LaunchableApp> {
        val needle = normalize(query)
        if (needle.isEmpty()) return emptyList()
        val ranked = apps.asSequence()
            .filter { it.packageName.isNotBlank() && it.activityClassName.isNotBlank() }
            .distinctBy { it.packageName to it.activityClassName }
            .mapNotNull { app ->
                val name = normalize(app.displayName)
                val rank = when {
                    name.isBlank() -> null
                    name == needle -> 0
                    name.startsWith(needle) -> 1
                    name.split(' ').any { it.startsWith(needle) } -> 2
                    name.contains(needle) -> 3
                    else -> null
                }
                if (rank == null) null else rank to app
            }
            .sortedWith(
                compareBy<Pair<Int, LaunchableApp>> { it.first }
                    .thenBy { normalize(it.second.displayName) }
                    .thenBy { it.second.packageName }
                    .thenBy { it.second.activityClassName }
            ).toList()
        val bestRank = ranked.firstOrNull()?.first ?: return emptyList()
        return ranked.asSequence().filter { it.first == bestRank }
            .map { it.second }.take(20).toList()
    }

    internal fun normalize(text: String): String {
        val withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("""\p{M}+"""), "")
            .lowercase(Locale.ROOT)
        return withoutAccents
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .trim()
            .replace(Regex("""\s+"""), " ")
    }
}
