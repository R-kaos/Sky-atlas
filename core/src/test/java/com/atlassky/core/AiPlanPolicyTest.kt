package com.atlassky.core

import org.junit.Assert.*
import org.junit.Test

class AiPlanPolicyTest {
    @Test fun validOpenAppIsOnlyAProposal() {
        assertEquals(
            AiPlan(AiAction.OPEN_APP, "Chess.com", "Abrir aplicativo"),
            AiPlanPolicy.validate("open_app", " Chess.com ", "Abrir aplicativo")
        )
    }

    @Test fun noOpPlanIsAllowed() {
        assertEquals(AiAction.NONE, AiPlanPolicy.validate("none", "", "Não suportado")?.action)
    }

    @Test fun refusesUnknownActions() {
        assertNull(AiPlanPolicy.validate("send_file", "A", ""))
        assertNull(AiPlanPolicy.validate("install_app", "A", ""))
        assertNull(AiPlanPolicy.validate("delete_file", "A", ""))
    }

    @Test fun noOpCannotNameAnApp() {
        assertNull(AiPlanPolicy.validate("none", "YouTube", ""))
    }

    @Test fun appNameMustBeSafeAndShort() {
        assertNull(AiPlanPolicy.validate("open_app", "", ""))
        assertNull(AiPlanPolicy.validate("open_app", "a".repeat(81), ""))
        assertNull(AiPlanPolicy.validate("open_app", "Câmera\nBad", ""))
    }

    @Test fun onlyValidHttpsOriginIsAccepted() {
        assertTrue(AiPlanPolicy.isValidGatewayOrigin("https://atlas.example.org"))
        assertTrue(AiPlanPolicy.isValidGatewayOrigin("https://atlas.example.org:8443/"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("http://atlas.example.org"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("https://alice:pw@atlas.example.org"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("https://atlas.example.org/custom"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("https://atlas.example.org?token=abc"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("https://atlas.example.org/#x"))
        assertFalse(AiPlanPolicy.isValidGatewayOrigin("file:///tmp/app"))
    }

    @Test fun trimOfAnAppNameDoesNotRemovePolicy() {
        assertEquals("Chess.com", AiPlanPolicy.validate("open_app", " Chess.com ", "")?.appName)
    }
}
