package com.atlassky.app.vision

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VisionPhase { IDLE, REQUESTING_PERMISSION, STARTING, ACTIVE, STOPPING }

data class VisionSnapshot(
    val phase: VisionPhase = VisionPhase.IDLE,
    val framesAnalyzed: Long = 0L,
    val changedPixelsPercent: Int = 0,
    val framesWithChanges: Long = 0L,
    val message: String = "A visão está desligada."
)

/**
 * In-process, ephemeral status only: no image or screen contents are stored.
 */
object VisionSession {
    private val internal = MutableStateFlow(VisionSnapshot())
    val state: StateFlow<VisionSnapshot> = internal.asStateFlow()

    fun publish(snapshot: VisionSnapshot) {
        internal.value = snapshot
    }

    fun frameProcessed(frames: Long, changedFrames: Long, changePercent: Int) {
        internal.value = internal.value.copy(
            phase = VisionPhase.ACTIVE,
            framesAnalyzed = frames,
            framesWithChanges = changedFrames,
            changedPixelsPercent = changePercent,
            message = "Captura ativa · análise local de alterações."
        )
    }
}
