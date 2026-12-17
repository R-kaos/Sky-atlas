package com.atlassky.core

/** Stable navigation IDs shared by mobile dock and desktop sidebar. */
enum class AtlasSection(val label: String) {
    ATLAS("Atlas"),
    CONVERSAS("Conversas"),
    BIBLIOTECA("Biblioteca"),
    AJUSTES("Ajustes")
}

/** Design contract: a stationary 4-item dock with a moving inner lens. */
object AtlasVisualGeometry {
    const val DOCK_HEIGHT = 67
    const val DOCK_RADIUS = 36
    const val DOCK_INSET = 5
    const val LENS_RADIUS = 29
    const val TOUCH_TARGET_ANDROID = 48
    const val DESKTOP_SIDEBAR_WIDTH = 264
    const val DESKTOP_BREAKPOINT = 760
    const val NAV_DURATION_MS = 360

    fun innerRadius(outerRadius: Int, inset: Int) =
        (outerRadius - inset).coerceAtLeast(0)

    fun dockFraction(section: AtlasSection): Float =
        section.ordinal / AtlasSection.entries.size.toFloat()
}
