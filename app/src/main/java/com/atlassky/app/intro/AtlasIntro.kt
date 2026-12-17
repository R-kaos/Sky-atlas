package com.atlassky.app.intro

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.core.IntroPoint
import com.atlassky.core.IntroTimeline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Fully rendered on device; no remote asset, audio, internet, or video.
 * A bright star leaves the dotted globe and traces the letter A one stroke at a time.
 */
@Composable
fun AtlasIntro(onFinished: () -> Unit) {
    val context = LocalContext.current
    val particles = remember { createParticles() }
    val animation = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }

    fun closeIntro() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    val motionScale = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        )
    }

    LaunchedEffect(motionScale) {
        if (IntroTimeline.skipForReducedMotion(motionScale)) {
            closeIntro()
        } else {
            animation.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = IntroTimeline.TOTAL_MS.toInt(),
                    easing = LinearEasing
                )
            )
            closeIntro()
        }
    }

    BackHandler { closeIntro() }
    val elapsed = (animation.value * IntroTimeline.TOTAL_MS).toLong()
    val brandAlpha = eased(IntroTimeline.fraction(elapsed, 5_750, 6_500))

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCinematicFrame(elapsed, particles)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = maxHeight * 0.23f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ATLAS SKY",
                color = Color(0xFFF2F9FF).copy(alpha = brandAlpha),
                fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 5.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "INTELIGÊNCIA ALÉM DO HORIZONTE",
                color = Color(0xFF98B7D9).copy(alpha = brandAlpha),
                modifier = Modifier.padding(top = 10.dp),
                fontSize = 9.sp,
                letterSpacing = 1.3.sp,
                textAlign = TextAlign.Center
            )
        }

        TextButton(
            onClick = { closeIntro() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 12.dp)
        ) {
            Text("Pular abertura", color = Color(0xFFB1C4DA), fontSize = 12.sp)
        }
    }
}

private data class CosmicParticle(
    val fieldX: Float,
    val fieldY: Float,
    val sphereX: Float,
    val sphereY: Float,
    val depth: Float,
    val radiusScale: Float,
    val phase: Float
)

private fun createParticles(): List<CosmicParticle> {
    val random = Random(5512026)
    val goldenAngle = PI * (3.0 - sqrt(5.0))
    return List(175) { index ->
        val v = 1.0 - 2.0 * (index + 0.5) / 175.0
        val radial = sqrt(1.0 - v * v)
        val azimuth = index * goldenAngle
        CosmicParticle(
            fieldX = random.nextFloat(),
            fieldY = random.nextFloat(),
            sphereX = (radial * cos(azimuth)).toFloat(),
            sphereY = v.toFloat(),
            depth = (radial * sin(azimuth)).toFloat(),
            radiusScale = 0.6f + random.nextFloat() * 0.8f,
            phase = random.nextFloat() * 6.28318f
        )
    }
}

private fun eased(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun interpolate(a: Offset, b: Offset, t: Float): Offset {
    val f = t.coerceIn(0f, 1f)
    return Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
}

private fun DrawScope.drawCinematicFrame(
    elapsed: Long,
    particles: List<CosmicParticle>
) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return

    drawRect(Color.Black)
    val galaxy = eased(IntroTimeline.fraction(elapsed, 3_250, 6_300))
    if (galaxy > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF000105), Color(0xFF061125), Color(0xFF050917))
            ),
            alpha = galaxy
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF2865C1).copy(alpha = .33f), Color.Transparent),
                center = Offset(width * .52f, height * .65f),
                radius = height * .52f
            ),
            radius = height * .52f,
            center = Offset(width * .52f, height * .65f),
            alpha = galaxy
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF533C98).copy(alpha = .18f), Color.Transparent),
                center = Offset(width * .18f, height * .31f),
                radius = width * .74f
            ),
            radius = width * .74f,
            center = Offset(width * .18f, height * .31f),
            alpha = galaxy
        )
    }

    val starAppearance = eased(IntroTimeline.fraction(
        elapsed, IntroTimeline.STAR_START, IntroTimeline.GLOBE_START
    ))
    val gathering = eased(IntroTimeline.fraction(elapsed, 1_400, 2_820))
    val scattering = eased(IntroTimeline.fraction(elapsed, 3_050, 4_050))
    val globeCenter = Offset(width * .5f, height * .86f)
    val globeRadius = min(width * .46f, height * .31f)

    // A sphere made entirely from individual stars. The lower hemisphere
    // stays partially below the screen, producing a planet-horizon silhouette.
    if (gathering > 0f && scattering < 1f) {
        val glow = gathering * (1f - scattering)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF2F82D8).copy(alpha = .22f * glow), Color.Transparent),
                center = globeCenter,
                radius = globeRadius * 1.8f
            ),
            radius = globeRadius * 1.8f,
            center = globeCenter
        )
        rotate(-8f, pivot = globeCenter) {
            drawOval(
                color = Color(0xFF65C4FF).copy(alpha = .18f * glow),
                topLeft = Offset(globeCenter.x - globeRadius, globeCenter.y - globeRadius * .22f),
                size = Size(globeRadius * 2f, globeRadius * .44f),
                style = Stroke(width = 1.3.dp.toPx())
            )
            drawOval(
                color = Color(0xFF65C4FF).copy(alpha = .12f * glow),
                topLeft = Offset(globeCenter.x - globeRadius * .75f, globeCenter.y - globeRadius),
                size = Size(globeRadius * 1.5f, globeRadius * 2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }

    particles.forEachIndexed { index, p ->
        val original = Offset(p.fieldX * width, p.fieldY * height)
        val planet = Offset(
            globeCenter.x + p.sphereX * globeRadius,
            globeCenter.y + p.sphereY * globeRadius
        )
        val assembled = interpolate(original, planet, gathering)
        val departure = Offset(
            (p.fieldX * 1.12f - .06f) * width,
            (p.fieldY * .84f + .02f) * height
        )
        val pos = interpolate(assembled, departure, scattering)
        val twinkle = (.83f + .17f * sin(elapsed / 750f + p.phase)).coerceIn(0f, 1f)
        val depthAlpha = if (p.depth < 0f) .32f else 1f
        val alpha = starAppearance * (.58f + .42f * depthAlpha) *
            (1f - scattering * .3f) * twinkle
        val radius = p.radiusScale * (if (index % 17 == 0) 1.8f else 1f) * 1.2.dp.toPx()
        drawCircle(
            color = Color(0xFFAADFFF).copy(alpha = alpha * .22f),
            radius = radius * 3.4f,
            center = pos
        )
        drawCircle(
            color = Color(0xFFE8FAFF).copy(alpha = alpha),
            radius = radius,
            center = pos
        )
    }

    val logoCenter = Offset(width * .5f, height * .44f)
    val logoScale = min(width * .48f, height * .27f)
    fun logo(point: IntroPoint): Offset = Offset(
        logoCenter.x + point.x * logoScale,
        logoCenter.y + point.y * logoScale
    )

    val trace = eased(IntroTimeline.fraction(
        elapsed, IntroTimeline.TRACE_START, IntroTimeline.TRACE_END
    ))
    val travel = eased(IntroTimeline.fraction(elapsed, 3_050, 4_000))
    val starStart = Offset(globeCenter.x, globeCenter.y - globeRadius * .66f)
    val letterStart = logo(IntroTimeline.strokes.first().from)

    if (elapsed >= 3_050L && elapsed <= 6_500L) {
        val cursor = if (elapsed < IntroTimeline.TRACE_START) {
            interpolate(starStart, letterStart, travel)
        } else {
            logo(IntroTimeline.traceAt(trace).point)
        }
        val beamAlpha = (1f - eased(IntroTimeline.fraction(elapsed, 5_700, 6_500)))
            .coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF6FCDFF).copy(alpha = .48f * beamAlpha), Color.Transparent),
                center = cursor,
                radius = 22.dp.toPx()
            ),
            center = cursor,
            radius = 22.dp.toPx()
        )
        drawCircle(
            color = Color(0xFFFFFFFF).copy(alpha = beamAlpha),
            radius = 3.dp.toPx(),
            center = cursor
        )
    }

    // Never draw a line when the star jumps from the right arm to the bar.
    IntroTimeline.strokes.forEach { segment ->
        val local = ((trace - segment.start) / (segment.end - segment.start)).coerceIn(0f, 1f)
        if (local > 0f) {
            val from = logo(segment.from)
            val to = logo(segment.from.interpolate(segment.to, local))
            drawLine(
                color = Color(0xFF449FDB).copy(alpha = .32f),
                start = from, end = to,
                strokeWidth = 13.dp.toPx(), cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFF2FAFF),
                start = from, end = to,
                strokeWidth = 3.8.dp.toPx(), cap = StrokeCap.Round
            )
        }
    }

    val orbital = eased(IntroTimeline.fraction(elapsed, 5_550, 6_500))
    if (orbital > 0f) {
        rotate(-27f, pivot = logoCenter) {
            drawOval(
                color = Color(0xFF87D9FF).copy(alpha = orbital * .78f),
                topLeft = Offset(
                    logoCenter.x - logoScale * .78f,
                    logoCenter.y - logoScale * .28f
                ),
                size = Size(logoScale * 1.56f, logoScale * .56f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
        val topStar = Offset(logoCenter.x, logoCenter.y - logoScale * .60f)
        drawCircle(
            color = Color(0xFFA5EAFF).copy(alpha = orbital * .28f),
            radius = 9.dp.toPx(), center = topStar
        )
        drawCircle(
            color = Color.White.copy(alpha = orbital),
            radius = 2.8.dp.toPx(), center = topStar
        )
    }
}
