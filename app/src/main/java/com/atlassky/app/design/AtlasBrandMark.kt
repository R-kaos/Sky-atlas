package com.atlassky.app.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Exact 100×100 master geometry from atlas-mark.svg.
 * Path M24 78 47 22 Q50 15 53 22 L76 78 M34 56 H66,
 * elliptical orbit rx44 ry18 rotated -29 degrees, discovery point (85,31).
 */
@Composable
fun AtlasBrandMark(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Canvas(modifier.size(size)) {
        drawAtlasMark(color)
    }
}

fun DrawScope.drawAtlasMark(color: Color) {
    val scaleFactor = minOf(size.width, size.height) / 100f
    val left = (size.width - scaleFactor * 100f) * .5f
    val top = (size.height - scaleFactor * 100f) * .5f
    translate(left, top) {
        scale(scaleFactor, scaleFactor, pivot = Offset.Zero) {
            val letter = Path().apply {
                moveTo(24f, 78f)
                lineTo(47f, 22f)
                quadraticBezierTo(50f, 15f, 53f, 22f)
                lineTo(76f, 78f)
                moveTo(34f, 56f)
                lineTo(66f, 56f)
            }
            drawPath(
                path = letter, color = color,
                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            rotate(-29f, pivot = Offset(50f, 51f)) {
                drawOval(
                    color = color,
                    topLeft = Offset(6f, 33f),
                    size = Size(88f, 36f),
                    style = Stroke(width = 3.5f)
                )
            }
            drawCircle(color = color, radius = 5f, center = Offset(85f, 31f))
        }
    }
}
