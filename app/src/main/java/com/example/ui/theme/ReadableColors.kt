package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.data.model.ResolvedKeyboardPalette

/** Preserve the selected color where possible, adjusting it only when it is hard to read. */
internal fun readableColor(color: Color, background: Color, backdrop: Color = Color.White): Color {
    val opaqueBackground = background.compositeOver(backdrop.compositeOver(Color.White))
    fun ratio(foreground: Color): Float {
        val fg = foreground.compositeOver(opaqueBackground).luminance()
        val bg = opaqueBackground.luminance()
        return (maxOf(fg, bg) + .05f) / (minOf(fg, bg) + .05f)
    }
    if (ratio(color) >= 4.5f) return color
    val target = if (ratio(Color.Black) >= ratio(Color.White)) Color.Black else Color.White
    return (1..20).asSequence().map { lerp(color, target, it / 20f) }
        .firstOrNull { ratio(it) >= 4.5f } ?: target
}

/** Preserve the accent while keeping a white glyph readable. */
internal fun darkIconTileColor(accent: Color): Color = readableColor(accent, Color.White)

/** Material components inside the IME must use the keyboard palette, not Compose's light default. */
internal fun keyboardColorScheme(palette: ResolvedKeyboardPalette): ColorScheme {
    val base = if (palette.isDark) darkColorScheme() else lightColorScheme()
    val surface = palette.background
    val onSurface = readableColor(palette.text, surface)
    val key = palette.key.compositeOver(surface)
    val onKey = readableColor(palette.text, key)
    val primary = readableColor(palette.accent, surface)
    val onPrimary = readableColor(palette.text, primary)
    return base.copy(
        background = surface, onBackground = onSurface,
        surface = surface, onSurface = onSurface,
        surfaceVariant = key, onSurfaceVariant = onKey,
        surfaceContainerLowest = surface, surfaceContainerLow = surface,
        surfaceContainer = key, surfaceContainerHigh = key, surfaceContainerHighest = key,
        primary = primary, onPrimary = onPrimary,
        primaryContainer = key, onPrimaryContainer = onKey,
        secondary = primary, onSecondary = onPrimary,
        secondaryContainer = key, onSecondaryContainer = onKey,
        outline = onSurface.copy(alpha = .7f), outlineVariant = onSurface.copy(alpha = .3f)
    )
}
