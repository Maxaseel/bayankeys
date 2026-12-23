package com.example.bubble

import androidx.compose.ui.graphics.toArgb
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode
import com.example.ui.theme.resolveAppColorScheme

internal data class BubbleAppearance(val dark: Boolean, val background: Int, val card: Int, val text: Int)

/** The accessibility service shares the application's surface colors, not the keyboard theme. */
internal fun bubbleAppearance(mode: ThemeMode, style: AppBackgroundStyle, systemDark: Boolean): BubbleAppearance {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM, ThemeMode.CUSTOM -> systemDark
    }
    val colors = resolveAppColorScheme(mode, systemDark, null, style)
    return BubbleAppearance(dark, colors.background.toArgb(), colors.surfaceContainerHigh.toArgb(), colors.onSurface.toArgb())
}
