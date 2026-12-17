package com.atlassky.app

import com.atlassky.app.ai.AiGateway
import com.atlassky.app.vision.*
import com.atlassky.core.RemoteTask
import org.junit.Assert.*
import org.junit.Test

class SessionTest {
    @Test fun lateFramesCannotRestartStoppedCapture() {
        VisionSession.publish(VisionSnapshot(phase = VisionPhase.ACTIVE))
        VisionSession.frameProcessed(4, 2, 35)
        assertEquals(4L, VisionSession.state.value.framesAnalyzed)
        for (phase in listOf(VisionPhase.STOPPING, VisionPhase.IDLE)) {
            VisionSession.publish(VisionSnapshot(phase = phase))
            VisionSession.frameProcessed(8, 3, 40)
            VisionSession.active { it.copy(analysis = "late") }
            assertEquals(VisionSnapshot(phase = phase), VisionSession.state.value)
        }
    }

    @Test fun textLimitsFollowGatewayContract() {
        assertTrue(AiGateway.validMessage(RemoteTask.CHAT, "uma\npergunta"))
        assertFalse(AiGateway.validMessage(RemoteTask.PLAN, "uma\npergunta"))
        assertFalse(AiGateway.validMessage(RemoteTask.PLAN, "x".repeat(241)))
        assertFalse(AiGateway.validMessage(RemoteTask.CHAT, "x".repeat(1801)))
    }
}
