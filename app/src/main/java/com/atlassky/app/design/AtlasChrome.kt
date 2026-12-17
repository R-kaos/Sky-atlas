package com.atlassky.app.design

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atlassky.core.AtlasSection
import com.atlassky.core.AtlasVisualGeometry

private val opticalEasing = CubicBezierEasing(.22f, .8f, .2f, 1f)

@Composable
fun AtlasHeader(
    wide: Boolean,
    palette: AtlasPalette,
    onMenu: () -> Unit,
    onNew: () -> Unit,
    onModel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(if (wide) 76.dp else 64.dp)
            .padding(horizontal = if (wide) 32.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (wide) 10.dp else 5.dp)
    ) {
        if (!wide) {
            TextButton(onClick = onMenu, modifier = Modifier.size(48.dp).semantics { contentDescription = "Menu" }) {
                Text("☰", color = palette.muted, fontSize = 22.sp)
            }
            AtlasBrandMark(color = palette.accent, size = 28.dp)
            Text(
                "Atlas", color = palette.text, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold, letterSpacing = (-.7).sp
            )
        } else {
            Text("Atlas", color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        TextButton(onClick = onModel) {
            Text(if (wide) "Atlas Auto ⌄" else "Auto ⌄", color = palette.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onNew, modifier = Modifier.size(48.dp).semantics { contentDescription = "Nova conversa" }) {
            Text("✎", fontSize = 23.sp, color = palette.muted)
        }
    }
}

@Composable
fun AtlasSidebar(
    palette: AtlasPalette,
    active: AtlasSection,
    sessionTitles: List<String>,
    onNavigate: (AtlasSection) -> Unit,
    onNew: () -> Unit,
    onHistory: () -> Unit
) {
    Column(
        modifier = Modifier.width(264.dp).fillMaxHeight()
            .background(palette.surface)
            .border(1.dp, palette.line)
            .padding(horizontal = 18.dp, vertical = 25.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 7.dp)) {
            AtlasBrandMark(palette.accent, size = 31.dp)
            Spacer(Modifier.width(10.dp))
            Text("Atlas", color = palette.text, fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onNew,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent, contentColor = palette.onAccent
            ),
            shape = RoundedCornerShape(13.dp)
        ) { Text("+  Nova conversa", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(22.dp))
        AtlasSection.entries.forEach { section ->
            val chosen = active == section
            Row(
                modifier = Modifier.fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (chosen) palette.raised else Color.Transparent)
                    .clickable { onNavigate(section) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AtlasNavGlyph(section, if (chosen) palette.accent else palette.muted)
                Spacer(Modifier.width(12.dp))
                Text(section.label,
                    color = if (chosen) palette.text else palette.muted,
                    fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(26.dp))
        Text(
            "RECENTES", fontSize = 11.sp,
            letterSpacing = 1.sp, color = palette.muted,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        Spacer(Modifier.height(9.dp))
        if (sessionTitles.isEmpty()) {
            Text("Nenhuma conversa ainda.",
                fontSize = 12.sp, color = palette.muted,
                modifier = Modifier.padding(horizontal = 10.dp))
        } else sessionTitles.takeLast(4).reversed().forEach { item ->
            Text(
                text = item, fontSize = 12.sp, color = palette.muted, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onHistory).padding(10.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = palette.line)
        Text(
            "Espaço pessoal  ·  dados desta sessão",
            color = palette.muted, fontSize = 12.sp,
            modifier = Modifier.padding(top = 14.dp, start = 8.dp)
        )
    }
}

/**
 * The dock shell is stationary. Only its 29dp-radius lens moves.
 * Transparent rounded layers provide the explicit compatibility fallback.
 * No claim of real optical refraction until a tested GPU shader is available.
 */
@Composable
fun AtlasGlassDock(
    palette: AtlasPalette,
    active: AtlasSection,
    reduceMotion: Boolean,
    onNavigate: (AtlasSection) -> Unit,
    modifier: Modifier = Modifier
) {
    var drag by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Float?>(null) }
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().height(67.dp)
            .pointerInput(active) {
                var lastX: Float? = null
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        lastX = change.position.x
                        if (!reduceMotion) drag = (change.position.x / size.width * 4f - .5f).coerceIn(0f, 3f)
                        change.consume()
                    },
                    onDragEnd = {
                        val x = lastX
                        if (x != null) {
                            val idx = (x / (size.width / 4f)).toInt().coerceIn(0, 3)
                            onNavigate(AtlasSection.entries[idx])
                        }
                        drag = null
                        lastX = null
                    },
                    onDragCancel = { drag = null; lastX = null }
                )
            }
            .shadow(8.dp, RoundedCornerShape(36.dp))
            .clip(RoundedCornerShape(36.dp))
            .background(palette.glass)
            .border(1.dp, palette.accent.copy(alpha = .24f), RoundedCornerShape(36.dp))
    ) {
        val widthOfItem = (maxWidth - 10.dp) / 4
        val destination = widthOfItem * (drag ?: active.ordinal.toFloat())
        val movement by animateDpAsState(
            targetValue = destination,
            animationSpec = tween(
                durationMillis = if (reduceMotion || drag != null) 0 else AtlasVisualGeometry.NAV_DURATION_MS,
                easing = opticalEasing
            ),
            label = "Atlas dock lens position"
        )
        Box(
            Modifier.offset(x = 5.dp + movement, y = 5.dp)
                .width(widthOfItem).height(57.dp)
                .shadow(3.dp, RoundedCornerShape(29.dp))
                .clip(RoundedCornerShape(29.dp))
                .background(palette.lens)
                .border(1.dp, palette.accent.copy(alpha = .32f), RoundedCornerShape(29.dp))
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
            AtlasSection.entries.forEach { section ->
                val selected = section == active
                val scaleFactor by animateFloatAsState(
                    targetValue = if (selected) 1.1f else .96f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 0 else 360,
                        easing = opticalEasing
                    ),
                    label = "Atlas active navigation icon scale"
                )
                Column(
                    modifier = Modifier.weight(1f).height(67.dp)
                        .clip(RoundedCornerShape(29.dp))
                        .semantics { this.selected = selected }
                        .clickable(role = Role.Tab) { onNavigate(section) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.graphicsLayer {
                        scaleX = scaleFactor
                        scaleY = scaleFactor
                    }) {
                        AtlasNavGlyph(section, if (selected) palette.accent else palette.muted)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        section.label,
                        fontSize = 10.sp,
                        color = if (selected) palette.text else palette.muted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun AtlasNavGlyph(section: AtlasSection, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val scaleFactor = size.width / 24f
        val w = 1.85f * scaleFactor
        fun p(x: Float, y: Float) = Offset(x * scaleFactor, y * scaleFactor)
        when (section) {
            AtlasSection.ATLAS -> {
                drawRoundRect(
                    color, topLeft = p(3f, 3f),
                    size = Size(18f * scaleFactor, 16f * scaleFactor),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f * scaleFactor),
                    style = Stroke(w)
                )
                drawLine(color, p(7f, 19f), p(5f, 22f), w)
            }
            AtlasSection.CONVERSAS -> {
                drawArc(color, startAngle = -65f, sweepAngle = 300f, useCenter = false,
                    style = Stroke(width = w),
                    topLeft = p(3f, 3f),
                    size = Size(18f * scaleFactor, 18f * scaleFactor))
                drawLine(color, p(3f, 3f), p(3f, 10f), w)
                drawLine(color, p(3f, 10f), p(10f, 10f), w)
                drawLine(color, p(12f, 7f), p(12f, 12f), w)
                drawLine(color, p(12f, 12f), p(16f, 15f), w)
            }
            AtlasSection.BIBLIOTECA -> {
                repeat(3) { i ->
                    drawRoundRect(color,
                        topLeft = p(3f + i * 6f, 4f),
                        size = Size(4f * scaleFactor, 16f * scaleFactor),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(1f),
                        style = Stroke(w))
                }
            }
            AtlasSection.AJUSTES -> {
                drawCircle(color, radius = 4f * scaleFactor,
                    center = p(12f, 12f), style = Stroke(w))
                for (i in 0..7) {
                    val angle = i * Math.PI / 4
                    val a = p(12f + (7.5f * kotlin.math.cos(angle)).toFloat(),
                        12f + (7.5f * kotlin.math.sin(angle)).toFloat())
                    val b = p(12f + (9.5f * kotlin.math.cos(angle)).toFloat(),
                        12f + (9.5f * kotlin.math.sin(angle)).toFloat())
                    drawLine(color, a, b, w, cap = StrokeCap.Round)
                }
            }
        }
    }
}
