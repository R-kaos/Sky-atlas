package com.atlassky.core

/**
 * Pure, deterministic timing for the ATLAS SKY cinematic entry.
 * All positions are expressed relative to the center of the letter A.
 * A foreground star traces one visible stroke at a time.
 */
enum class IntroPhase {
    BLACK,
    STARS,
    GLOBE,
    SCATTER,
    DRAW_A,
    GALAXY,
    REVEAL,
    COMPLETE
}

data class IntroPoint(val x: Float, val y: Float) {
    fun interpolate(to: IntroPoint, amount: Float): IntroPoint {
        val t = amount.coerceIn(0f, 1f)
        return IntroPoint(x + (to.x - x) * t, y + (to.y - y) * t)
    }
}

data class LetterStroke(
    val from: IntroPoint,
    val to: IntroPoint,
    val start: Float,
    val end: Float
)

data class TracePosition(
    val point: IntroPoint,
    val activeStroke: Int,
    val completion: Float
)

object IntroTimeline {
    const val TOTAL_MS = 7_200L
    const val STAR_START = 350L
    const val GLOBE_START = 1_400L
    const val SCATTER_START = 3_050L
    const val TRACE_START = 4_000L
    const val TRACE_END = 5_700L
    const val GALAXY_START = 5_700L
    const val REVEAL_START = 6_300L

    // Continuous left arm → apex → right arm. Then the star jumps to the bar
    // and draws the bar; that jump never draws an unintended connecting line.
    val strokes: List<LetterStroke> = listOf(
        LetterStroke(IntroPoint(-0.48f, 0.47f), IntroPoint(0f, -0.48f), 0f, 0.38f),
        LetterStroke(IntroPoint(0f, -0.48f), IntroPoint(0.48f, 0.47f), 0.38f, 0.76f),
        LetterStroke(IntroPoint(-0.24f, 0.09f), IntroPoint(0.24f, 0.09f), 0.76f, 1f)
    )

    fun phaseAt(elapsedMs: Long): IntroPhase = when {
        elapsedMs >= TOTAL_MS -> IntroPhase.COMPLETE
        elapsedMs >= REVEAL_START -> IntroPhase.REVEAL
        elapsedMs >= GALAXY_START -> IntroPhase.GALAXY
        elapsedMs >= TRACE_START -> IntroPhase.DRAW_A
        elapsedMs >= SCATTER_START -> IntroPhase.SCATTER
        elapsedMs >= GLOBE_START -> IntroPhase.GLOBE
        elapsedMs >= STAR_START -> IntroPhase.STARS
        else -> IntroPhase.BLACK
    }

    fun fraction(elapsedMs: Long, start: Long, end: Long): Float {
        require(end > start) { "End must be later than start" }
        return ((elapsedMs - start).toFloat() / (end - start)).coerceIn(0f, 1f)
    }

    fun traceAt(completion: Float): TracePosition {
        val t = completion.coerceIn(0f, 1f)
        val active = strokes.indexOfFirst { t < it.end }
            .let { if (it < 0) strokes.lastIndex else it }
        val stroke = strokes[active]
        val local = ((t - stroke.start) / (stroke.end - stroke.start)).coerceIn(0f, 1f)
        return TracePosition(stroke.from.interpolate(stroke.to, local), active, t)
    }

    fun skipForReducedMotion(animationScale: Float): Boolean = animationScale <= 0f
}
