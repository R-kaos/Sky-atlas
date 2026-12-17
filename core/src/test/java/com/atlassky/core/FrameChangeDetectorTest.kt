package com.atlassky.core

import org.junit.Assert.*
import org.junit.Test

class FrameChangeDetectorTest {
    @Test fun firstFrameEstablishesBaseline() {
        val detector = FrameChangeDetector()
        assertEquals(FrameChange(0, false), detector.inspect(intArrayOf(10, 20, 30, 40)))
    }

    @Test fun identicalFrameDoesNotRegisterChange() {
        val detector = FrameChangeDetector()
        detector.inspect(intArrayOf(10, 20, 30, 40))
        assertEquals(FrameChange(0, false), detector.inspect(intArrayOf(10, 20, 30, 40)))
    }

    @Test fun percentageIsCalculatedPerSample() {
        val detector = FrameChangeDetector()
        detector.inspect(intArrayOf(0, 0, 0, 0))
        assertEquals(FrameChange(50, true), detector.inspect(intArrayOf(40, 0, 25, 23)))
    }

    @Test fun thresholdFiltersSmallChanges() {
        val detector = FrameChangeDetector(30)
        detector.inspect(intArrayOf(25, 50))
        assertEquals(FrameChange(0, false), detector.inspect(intArrayOf(53, 71)))
    }

    @Test fun resetClearsPreviousFrame() {
        val detector = FrameChangeDetector()
        detector.inspect(intArrayOf(0, 0))
        detector.reset()
        assertEquals(FrameChange(0, false), detector.inspect(intArrayOf(255, 255)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyGridIsInvalid() {
        FrameChangeDetector().inspect(intArrayOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidLuminanceIsRejected() {
        FrameChangeDetector().inspect(intArrayOf(256))
    }
}
