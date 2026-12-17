package com.atlassky.core

/** A confirmation belongs to one advertised launcher component with its reviewed label. */
object ActionSafetyGate {
    fun revalidate(confirmed: LaunchableApp, available: List<LaunchableApp>): LaunchableApp? =
        available.singleOrNull {
            it == confirmed && it.packageName.isNotBlank() && it.activityClassName.isNotBlank() &&
                it.displayName.isNotBlank() && it.displayName.none { char ->
                    char.isISOControl() || char in '\u202a'..'\u202e' || char in '\u2066'..'\u2069'
                }
        }
}
