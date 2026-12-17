package com.atlassky.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualNavigationTest {
    @Test fun navigationHasStableFourItems() {
        assertEquals(
            listOf("Atlas", "Conversas", "Biblioteca", "Ajustes"),
            AtlasSection.entries.map { it.label }
        )
    }

    @Test fun outerAndInnerRadiiRemainConcentric() {
        assertEquals(
            31, AtlasVisualGeometry.innerRadius(
                AtlasVisualGeometry.DOCK_RADIUS, AtlasVisualGeometry.DOCK_INSET
            )
        )
        assertTrue(AtlasVisualGeometry.LENS_RADIUS <= 31)
    }

    @Test fun mobileTouchAreaIsAtLeast48dp() {
        assertTrue(AtlasVisualGeometry.TOUCH_TARGET_ANDROID >= 48)
    }

    @Test fun lensDestinationsArePredictable() {
        assertEquals(0f, AtlasVisualGeometry.dockFraction(AtlasSection.ATLAS), 0.0001f)
        assertEquals(.75f, AtlasVisualGeometry.dockFraction(AtlasSection.AJUSTES), 0.0001f)
    }
}
