package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadableColorsTest {
    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
    }

    @Test fun keyboardMaterialColorsFollowLightAndDarkPalettes() {
        listOf(ThemeMode.DARK, ThemeMode.LIGHT).forEach { mode ->
            val palette = KeyboardThemeConfig(themeMode = mode).resolvePalette(false)
            val scheme = keyboardColorScheme(palette)
            assertEquals(palette.background, scheme.background)
            assertTrue(contrast(scheme.onBackground, scheme.background) >= 4.5f)
            assertTrue(contrast(scheme.primary, scheme.background) >= 4.5f)
            assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5f)
        }
    }

    @Test fun lowContrastCustomColorsBecomeReadableWithoutChangingGoodOnes() {
        val black = Color.Black
        val white = Color.White
        assertEquals(white, readableColor(white, black))
        assertTrue(contrast(readableColor(black, black), black) >= 4.5f)
        assertTrue(contrast(readableColor(white, white), white) >= 4.5f)
    }

    @Test fun appDefaultsAndCustomButtonTextAreReadable() {
        for (mode in listOf(ThemeMode.DARK, ThemeMode.LIGHT)) {
            val default = resolveAppColorScheme(mode, false, null, AppBackgroundStyle.WARM)
            assertTrue(contrast(default.primary, default.surface) >= 4.5f)
            assertTrue(contrast(default.onPrimary, default.primary) >= 4.5f)
            for (accent in listOf(Color(0xFF111111), Color(0xFFEEEEEE))) {
                val scheme = resolveAppColorScheme(mode, false, accent, AppBackgroundStyle.WARM)
                assertEquals(accent, scheme.primary)
                assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5f)
            }
        }
    }
}
