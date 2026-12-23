package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import com.example.ui.theme.appFontDensity
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadableColorsTest {
    @Test fun appFontScalingKeepsDeviceDensityAndSystemFontPreference() {
        val system = Density(density = 2f, fontScale = 1.4f)
        assertEquals(2f, appFontDensity(system, 1.25f).density, 0.001f)
        assertEquals(1.75f, appFontDensity(system, 1.25f).fontScale, 0.001f)
        assertEquals(1.4f, appFontDensity(system, 1f).fontScale, 0.001f)
    }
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

    @Test fun appSurfaceAndAccentRolesRemainReadableInAllBackgroundModes() {
        for (mode in listOf(ThemeMode.DARK, ThemeMode.LIGHT)) {
            for (background in AppBackgroundStyle.entries) {
                for (accent in listOf(null, Color(0xFFFFE600), Color(0xFF001433))) {
                    val scheme = resolveAppColorScheme(mode, false, accent, background)
                    assertTrue(contrast(scheme.onBackground, scheme.background) >= 4.5f)
                    assertTrue(contrast(scheme.onSurface, scheme.surface) >= 4.5f)
                    assertTrue(contrast(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5f)
                    assertTrue(contrast(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f)
                    assertTrue(contrast(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5f)
                    assertTrue(contrast(scheme.onTertiaryContainer, scheme.tertiaryContainer) >= 4.5f)
                }
            }
        }
    }

    @Test fun lightModeUsesBrightSurfacesAndDarkLegibleText() {
        for (style in AppBackgroundStyle.entries) {
            for (accent in listOf(null, Color(0xFFFFE600), Color(0xFF001433))) {
                val scheme = resolveAppColorScheme(ThemeMode.LIGHT, true, accent, style)
                assertTrue(scheme.background.luminance() > 0.95f)
                assertTrue(scheme.surfaceContainerLow.luminance() < scheme.background.luminance())
                assertEquals(scheme.surface, scheme.surfaceTint)
                for (background in listOf(scheme.background, scheme.surface, scheme.surfaceContainerLow,
                    scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)) {
                    assertTrue(contrast(scheme.onSurface, background) >= 7f)
                    assertTrue(contrast(scheme.onSurfaceVariant, background) >= 7f)
                }
                assertTrue(contrast(Color.White, darkIconTileColor(scheme.primary)) >= 4.5f)
            }
        }
        val light = resolveAppColorScheme(ThemeMode.LIGHT, true, null, AppBackgroundStyle.WARM)
        val system = resolveAppColorScheme(ThemeMode.SYSTEM, false, null, AppBackgroundStyle.WARM)
        assertEquals(Color.White, light.background)
        assertEquals(light, system)
    }

    @Test fun darkSurfacesUseWhiteTextAndIconAccentsKeepContrast() {
        for (background in AppBackgroundStyle.entries) {
            val scheme = resolveAppColorScheme(ThemeMode.DARK, false, null, background)
            assertEquals(Color.White, scheme.onBackground)
            assertEquals(Color.White, scheme.onSurface)
            assertEquals(Color.White, scheme.onSurfaceVariant)
            assertTrue(contrast(Color.White, scheme.surfaceVariant) >= 4.5f)
            assertTrue(contrast(Color.White, darkIconTileColor(scheme.primary)) >= 4.5f)
        }
        for (accent in listOf(Color(0xFF001433), Color(0xFFFFE600), Color(0xFF4C9BFF))) {
            assertTrue(contrast(Color.White, darkIconTileColor(accent)) >= 4.5f)
        }
    }
}
