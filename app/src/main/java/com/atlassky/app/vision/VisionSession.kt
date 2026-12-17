package com.atlassky.app.vision

import com.atlassky.core.ScreenReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class VisionPhase { IDLE, REQUESTING_PERMISSION, STARTING, ACTIVE, STOPPING }

data class VisionSnapshot(
    val phase: VisionPhase = VisionPhase.IDLE,
    val framesAnalyzed: Long = 0L,
    val changedPixelsPercent: Int = 0,
    val framesWithChanges: Long = 0L,
    val message: String = "A visão está desligada.",
    val reading: ScreenReading? = null,
    val analyzing: Boolean = false,
    val analysis: String = "",
    val latencyMs: Long = 0,
    val heapMb: Long = 0
)

object VisionSession {
    private val internal = MutableStateFlow(VisionSnapshot())
    val state = internal.asStateFlow()

    fun publish(snapshot: VisionSnapshot) {
        internal.value = snapshot
    }

    internal fun active(update: (VisionSnapshot) -> VisionSnapshot) = internal.update {
        if (it.phase == VisionPhase.ACTIVE) update(it) else it
    }

    fun frameProcessed(frames: Long, changedFrames: Long, changePercent: Int) = active {
        it.copy(framesAnalyzed = frames, framesWithChanges = changedFrames,
            changedPixelsPercent = changePercent, message = "Captura ativa · análise local de alterações.")
    }
}
