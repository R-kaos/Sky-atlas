package com.atlassky.core

import org.junit.Assert.*
import org.junit.Test

class ActionSafetyGateTest {
    private val reviewed = LaunchableApp("com.maps", "com.maps.Main", "Mapas")

    @Test fun requiresSameComponentAndVisibleLabel() {
        assertEquals(reviewed, ActionSafetyGate.revalidate(reviewed, listOf(reviewed)))
        for (candidate in listOf(reviewed.copy(packageName = "other"), reviewed.copy(displayName = "Outro"),
            reviewed.copy(activityClassName = "Other"))) {
            assertNull(ActionSafetyGate.revalidate(reviewed, listOf(candidate)))
        }
        assertNull(ActionSafetyGate.revalidate(reviewed, emptyList()))
    }

    @Test fun rejectsMisleadingLabel() {
        val spoof = reviewed.copy(displayName = "Mapas\u202e")
        assertNull(ActionSafetyGate.revalidate(spoof, listOf(spoof)))
    }
}
