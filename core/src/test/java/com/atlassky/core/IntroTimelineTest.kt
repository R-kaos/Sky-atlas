package com.atlassky.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroTimelineTest {
    @Test fun phasesProgressInTheCorrectOrder() {
        assertEquals(IntroPhase.BLACK, IntroTimeline.phaseAt(0))
        assertEquals(IntroPhase.STARS, IntroTimeline.phaseAt(350))
        assertEquals(IntroPhase.GLOBE, IntroTimeline.phaseAt(1400))
        assertEquals(IntroPhase.SCATTER, IntroTimeline.phaseAt(3050))
        assertEquals(IntroPhase.DRAW_A, IntroTimeline.phaseAt(4000))
        assertEquals(IntroPhase.GALAXY, IntroTimeline.phaseAt(5700))
        assertEquals(IntroPhase.REVEAL, IntroTimeline.phaseAt(6300))
        assertEquals(IntroPhase.COMPLETE, IntroTimeline.phaseAt(7200))
    }

    @Test fun phaseHandlesTimesOutsideTheSequence() {
        assertEquals(IntroPhase.BLACK, IntroTimeline.phaseAt(-10))
        assertEquals(IntroPhase.COMPLETE, IntroTimeline.phaseAt(99_000))
    }

    @Test fun transitionFractionsAreClamped() {
        assertEquals(0f, IntroTimeline.fraction(0, 100, 300), 0.0001f)
        assertEquals(.5f, IntroTimeline.fraction(200, 100, 300), 0.0001f)
        assertEquals(1f, IntroTimeline.fraction(500, 100, 300), 0.0001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun fractionRejectsInvalidDuration() {
        IntroTimeline.fraction(100, 200, 200)
    }

    @Test fun aStartsAtBottomLeftAndReachesTheApex() {
        assertEquals(IntroPoint(-.48f, .47f), IntroTimeline.traceAt(0f).point)
        assertEquals(IntroPoint(0f, -.48f), IntroTimeline.traceAt(.38f).point)
    }

    @Test fun aDrawsSecondArmBeforeCrossbar() {
        assertEquals(IntroPoint(.48f, .47f), IntroTimeline.traceAt(.75999f).point
            .let { IntroPoint(it.x.coerceAtLeast(.479f), it.y.coerceAtLeast(.469f)) })
        assertEquals(2, IntroTimeline.traceAt(.76f).activeStroke)
        assertEquals(IntroPoint(-.24f, .09f), IntroTimeline.traceAt(.76f).point)
        assertEquals(IntroPoint(.24f, .09f), IntroTimeline.traceAt(1f).point)
    }

    @Test fun tracePositionsNeverExceedBounds() {
        for (step in 0..100) {
            val p = IntroTimeline.traceAt(step / 100f).point
            assertTrue(p.x in -.5f.. .5f)
            assertTrue(p.y in -.5f.. .5f)
        }
    }

    @Test fun reducedMotionSkipsIntroAndOrdinaryScaleDoesNot() {
        assertTrue(IntroTimeline.skipForReducedMotion(0f))
        assertFalse(IntroTimeline.skipForReducedMotion(.5f))
        assertFalse(IntroTimeline.skipForReducedMotion(1f))
    }
}
