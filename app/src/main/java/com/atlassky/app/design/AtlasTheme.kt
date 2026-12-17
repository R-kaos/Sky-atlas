package com.atlassky.app.design

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Tokens transcribed from Atlas_Direcao_Visual.md v1.0, 17/12/2026. */
data class AtlasPalette(
    val background: Color,
    val surface: Color,
    val raised: Color,
    val text: Color,
    val muted: Color,
    val subtle: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val glass: Color,
    val lens: Color
)

val AtlasDark = AtlasPalette(
    background = Color(0xFF141918),
    surface = Color(0xFF1D2423),
    raised = Color(0xFF252E2C),
    text = Color(0xFFEDF2ED),
    muted = Color(0xFF9AA9A4),
    subtle = Color(0xFF778580),
    line = Color(0xFF34413D),
    accent = Color(0xFFA8C9C2),
    onAccent = Color(0xFF162522),
    glass = Color(38, 49, 46, 189),
    lens = Color(170, 201, 194, 43)
)

val AtlasLight = AtlasPalette(
    background = Color(0xFFF2F4F0),
    surface = Color.White,
    raised = Color(0xFFE7ECE7),
    text = Color(0xFF172622),
    muted = Color(0xFF52665E),
    subtle = Color(0xFF66766D),
    line = Color(0xFFCDD8D0),
    accent = Color(0xFF315F55),
    onAccent = Color.White,
    glass = Color(248, 251, 247, 196),
    lens = Color(80, 122, 106, 31)
)

enum class AtlasThemeSetting { SYSTEM, DARK, LIGHT }

object AtlasPreferences {
    private const val NAME = "atlas_visual_preferences"
    private const val THEME = "theme"
    private const val REDUCED_MOTION = "reduce_motion"

    fun getTheme(context: Context): AtlasThemeSetting {
        val name = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(THEME, AtlasThemeSetting.DARK.name)
        return AtlasThemeSetting.entries.firstOrNull { it.name == name } ?: AtlasThemeSetting.DARK
    }

    fun setTheme(context: Context, theme: AtlasThemeSetting) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putString(THEME, theme.name).apply()
    }

    fun reduceMotion(context: Context): Boolean =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getBoolean(REDUCED_MOTION, false)

    fun setReduceMotion(context: Context, enabled: Boolean) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(REDUCED_MOTION, enabled).apply()
    }
}

@Composable
fun AtlasTheme(
    setting: AtlasThemeSetting,
    reduceMotion: Boolean = false,
    content: @Composable (AtlasPalette) -> Unit
) {
    val dark = when (setting) {
        AtlasThemeSetting.DARK -> true
        AtlasThemeSetting.LIGHT -> false
        AtlasThemeSetting.SYSTEM -> isSystemInDarkTheme()
    }
    val destination = if (dark) AtlasDark else AtlasLight
    val spec = tween<Color>(durationMillis = if (reduceMotion) 0 else 225)
    val background by animateColorAsState(destination.background, spec, label = "background")
    val surface by animateColorAsState(destination.surface, spec, label = "surface")
    val raised by animateColorAsState(destination.raised, spec, label = "raised")
    val textColor by animateColorAsState(destination.text, spec, label = "text")
    val muted by animateColorAsState(destination.muted, spec, label = "muted")
    val subtle by animateColorAsState(destination.subtle, spec, label = "subtle")
    val line by animateColorAsState(destination.line, spec, label = "border")
    val accent by animateColorAsState(destination.accent, spec, label = "accent")
    val onAccent by animateColorAsState(destination.onAccent, spec, label = "onAccent")
    val glass by animateColorAsState(destination.glass, spec, label = "glass")
    val lens by animateColorAsState(destination.lens, spec, label = "lens")
    val p = AtlasPalette(background, surface, raised, textColor, muted, subtle,
        line, accent, onAccent, glass, lens)
    val colors = if (dark) darkColorScheme(
        primary = p.accent, onPrimary = p.onAccent,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.raised, onSurfaceVariant = p.muted,
        outline = p.line, secondary = p.accent
    ) else lightColorScheme(
        primary = p.accent, onPrimary = p.onAccent,
        background = p.background, onBackground = p.text,
        surface = p.surface, onSurface = p.text,
        surfaceVariant = p.raised, onSurfaceVariant = p.muted,
        outline = p.line, secondary = p.accent
    )
    MaterialTheme(colorScheme = colors) { content(p) }
}
