package com.atlassky.core

import kotlin.math.abs

/** Detects visual changes between equal-sized, downsampled luminance grids. */
data class FrameChange(val changedPixelsPercent: Int, val changed: Boolean)

class FrameChangeDetector(private val luminanceThreshold: Int = 24) {
    init {
        require(luminanceThreshold in 1..255)
    }

    private var previous: IntArray? = null

    fun inspect(luminanceGrid: IntArray): FrameChange {
        require(luminanceGrid.isNotEmpty()) { "The frame grid must not be empty." }
        require(luminanceGrid.all { it in 0..255 }) { "Luminance must be between 0 and 255." }

        val before = previous
        previous = luminanceGrid.copyOf()

        if (before == null || before.size != luminanceGrid.size) {
            return FrameChange(0, false)
        }

        var changed = 0
        for (i in luminanceGrid.indices) {
            if (abs(luminanceGrid[i] - before[i]) >= luminanceThreshold) changed++
        }
        return FrameChange(changed * 100 / luminanceGrid.size, changed > 0)
    }

    fun reset() {
        previous = null
    }
}
