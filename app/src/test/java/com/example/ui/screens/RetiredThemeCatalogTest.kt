package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetiredThemeCatalogTest {
    private val removedPrefixes = listOf(
        "asset_romantic_", "asset_simple_", "asset_neon_", "asset_nature_", "asset_kawaii_",
        "asset_trending_", "asset_hot_", "asset_fun_", "asset_glitter_"
    )

    @Test fun excludedCategoriesDisappearFromCatalogAndSettingsSearch() {
        assertTrue(KeyboardThemePresets.all.none { preset -> removedPrefixes.any(preset.id::startsWith) })
        for (query in listOf("رومانسي", "رومنسي", "بسيط", "نيون", "طبيعة", "لطيف", "رائج", "مرح", "بريق")) {
            val presetIds = searchSettings(query).mapNotNull { it.target?.removePrefix("preset:") }
            assertTrue(query, presetIds.none { id -> removedPrefixes.any(id::startsWith) })
        }
        // Names containing similar words in different categories remain available.
        assertTrue(KeyboardThemePresets.all.any { it.id == "darkmode_minimal_dark" })
        assertTrue(KeyboardThemePresets.all.any { it.id == "zip_prism_neon" })
        assertTrue(KeyboardThemePresets.all.any { it.id == "asset_aesthetic_sparkle_horse" })
    }

    @Test fun existingSelectionAndSystemFallbackKeepTheirOriginalColors() {
        // Color values are from the pre-removal catalog, saved by applyThemePreset.
        val light = KeyboardThemeConfig(
            presetId = "asset_fun_skeleton", themeMode = ThemeMode.LIGHT,
            backgroundArgb = 0xFF5383B3, keyArgb = 0xFF73B6F9, specialKeyArgb = 0xFF639DD6,
            accentArgb = 0xFFFFFFFF, textArgb = 0xFFFFFFFF
        )
        val resolvedLight = light.resolvePalette(isSystemDark = false)
        assertEquals(Color(0xFF5383B3), resolvedLight.background)
        assertEquals(Color(0xFF73B6F9), resolvedLight.key)
        assertEquals(Color(0xFF639DD6), resolvedLight.specialKey)
        assertEquals(Color(0xFF5383B3), resolvedLight.toolbarBackground)
        assertFalse(resolvedLight.isDark)

        val system = light.copy(themeMode = ThemeMode.SYSTEM)
        assertEquals(resolvedLight, system.resolvePalette(isSystemDark = false))
        assertEquals(Color(KeyboardThemePresets.midnightEmerald.backgroundArgb),
            system.resolvePalette(isSystemDark = true).background)

        val dark = KeyboardThemeConfig(
            presetId = "asset_romantic_balloons", themeMode = ThemeMode.DARK,
            backgroundArgb = 0xFF680626, keyArgb = 0xFF900935, specialKeyArgb = 0xFF7C082E,
            accentArgb = 0xFFFF5592, textArgb = 0xFFFFDDE5
        )
        assertEquals(Color(0xFF680626), dark.resolvePalette(isSystemDark = false).background)
        assertEquals(Color(KeyboardThemePresets.ivoryPaper.backgroundArgb),
            dark.copy(themeMode = ThemeMode.SYSTEM).resolvePalette(isSystemDark = false).background)
    }

    @Test fun unknownPresetStillFallsBackToDefault() {
        val config = KeyboardThemeConfig(presetId = "asset_fun_unknown", themeMode = ThemeMode.DARK, backgroundArgb = 0xFF123456)
        assertEquals(Color(KeyboardThemePresets.midnightEmerald.backgroundArgb), config.resolvePalette(true).background)
    }
}
