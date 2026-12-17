package com.atlassky.app.design

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import android.graphics.RectF
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * New Atlas design-master splash, compatible with the pre-existing cosmic intro.
 * Native vector geometry matches the provided atlas-mark.svg.
 * Draws A (150-1000 ms), orbit (520-1470 ms), halos, discovery point,
 * brand and a FLIP-like motion to the home header. No external assets.
 */
@Composable
fun AtlasSignatureIntro(
    palette: AtlasPalette,
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val value = remember { Animatable(0f) }
    var exited by remember { mutableStateOf(false) }
    fun finish() {
        if (!exited) {
            exited = true
            onFinished()
        }
    }
    val systemScale = remember {
        Settings.Global.getFloat(context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    LaunchedEffect(reduceMotion, systemScale) {
        if (reduceMotion || systemScale <= 0f) {
            delay(250)
            finish()
        } else {
            value.animateTo(1f, tween(3350, easing = LinearEasing))
            finish()
        }
    }
    BackHandler { finish() }
    val ms = value.value * 3350f
    val alphaWord = segment(ms, 1050f, 1550f)
    val alphaTag = segment(ms, 1320f, 1820f)
    val exiting = segment(ms, 2650f, 3350f)

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val compact = maxWidth < 760.dp
        Canvas(Modifier.fillMaxSize()) {
            val viewport = size
            val base = min(viewport.width * .34f, 145.dp.toPx())
            val travel = smooth(segment(ms, 2200f, 3350f))
            val origin = Offset(viewport.width * .5f, viewport.height * .43f)
            val destination = Offset(
                if (compact) 80.dp.toPx() else 66.dp.toPx(),
                44.dp.toPx()
            )
            val pivot = Offset(
                origin.x + (destination.x - origin.x) * travel,
                origin.y + (destination.y - origin.y) * travel
            )
            val markSize = base * (1f - travel * .75f)
            val progressA = smooth(segment(ms, 150f, 1000f))
            val progressOrbit = smooth(segment(ms, 520f, 1470f))
            val pointAlpha = smooth(segment(ms, 1160f, 1440f))

            // Two subtle expanding contours, not particle effects.
            for (index in 0..1) {
                val start = 550f + index * 260f
                val t = segment(ms, start, start + 1700f)
                if (t > 0f && t < 1f) {
                    drawOval(
                        color = palette.line.copy(alpha = (.42f * (1f - t))),
                        topLeft = Offset(
                            pivot.x - markSize * (.53f + t * .63f),
                            pivot.y - markSize * (.53f + t * .63f)
                        ),
                        size = Size(
                            markSize * (1.06f + t * 1.26f),
                            markSize * (1.06f + t * 1.26f)
                        ),
                        style = Stroke(1.dp.toPx())
                    )
                }
            }
            translate(pivot.x - markSize * .5f, pivot.y - markSize * .5f) {
                scale(markSize / 100f, markSize / 100f, pivot = Offset.Zero) {
                    val a = AndroidPath().apply {
                        moveTo(24f, 78f)
                        lineTo(47f, 22f)
                        quadTo(50f, 15f, 53f, 22f)
                        lineTo(76f, 78f)
                        moveTo(34f, 56f)
                        lineTo(66f, 56f)
                    }
                    drawPartial(a, progressA, palette.accent, 7f)
                    val orbit = AndroidPath().apply {
                        addOval(RectF(6f, 33f, 94f, 69f), AndroidPath.Direction.CW)
                        transform(Matrix().apply { setRotate(-29f, 50f, 51f) })
                    }
                    drawPartial(orbit, progressOrbit, palette.accent, 3.5f)
                    drawCircle(
                        palette.accent.copy(alpha = pointAlpha),
                        radius = 5f,
                        center = Offset(85f, 31f)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center)
                .offset(y = maxHeight * .14f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Atlas", color = palette.text.copy(alpha = alphaWord * (1f - exiting)),
                fontSize = 49.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2).sp, textAlign = TextAlign.Center
            )
            Text(
                "O conhecimento em movimento.",
                color = palette.muted.copy(alpha = alphaTag * (1f - exiting)),
                fontSize = 13.sp, modifier = Modifier.padding(top = 7.dp),
                textAlign = TextAlign.Center
            )
        }
        TextButton(
            modifier = Modifier.align(Alignment.BottomEnd)
                .navigationBarsPadding().padding(end = 18.dp, bottom = 12.dp),
            onClick = { finish() }
        ) {
            Text("Pular abertura", color = palette.muted)
        }
    }
}

private fun segment(ms: Float, start: Float, end: Float): Float =
    ((ms - start) / (end - start)).coerceIn(0f, 1f)

private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    // Smooth transition on both ends; the visual master uses .22,.8,.2,1.
    return x * x * (3f - 2f * x)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPartial(
    path: AndroidPath,
    progress: Float,
    color: Color,
    width: Float
) {
    if (progress <= 0f) return
    val lengths = mutableListOf<Float>()
    val measurement = PathMeasure(path, false)
    do { lengths.add(measurement.length) } while (measurement.nextContour())
    var remaining = lengths.sum() * progress.coerceIn(0f, 1f)
    val cutter = PathMeasure(path, false)
    val clipped = AndroidPath()
    do {
        val n = min(remaining, cutter.length)
        if (n > 0f) cutter.getSegment(0f, n, clipped, true)
        remaining -= n
    } while (remaining > 0f && cutter.nextContour())
    drawPath(
        clipped.asComposePath(), color,
        style = Stroke(width = width, cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round)
    )
}
