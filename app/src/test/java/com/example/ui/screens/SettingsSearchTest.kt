package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.data.model.BuiltinBotAction
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.ToolbarAction
import com.example.data.model.UserKeyboardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    @Test fun findsIndividualSettingsInBothLanguagesAndNormalizesArabic() {
        val cases = mapOf(
            "ارتفاع" to ("KEYBOARD" to "size"),
            "حجم الايقونات" to ("TOOLBAR" to "toolbar"),
            "سرعة الكلمات" to ("KEYBOARD" to "paste"),
            "التعلم المستمر" to ("KEYBOARD" to "languages"),
            "translation endpoint" to ("" to "translation"),
            "ترقيم" to ("" to ""),
            "الاحتفاظ بالحافظة" to ("" to "privacy"),
            "deepgram" to ("" to ""),
            "deepl" to ("" to "translation"),
            "التفكير المتأني" to ("" to "settings"),
        )
        cases.forEach { (query, expected) ->
            assertTrue("$query should find ${expected.first}/${expected.second}",
                searchSettings(query).any { it.section == expected.first && it.group == expected.second })
        }
        assertTrue(searchSettings("xxxxxxxxxx").isEmpty())
        assertTrue(searchSettings("   ").isEmpty())
    }

    @Test fun highlightsArabicNormalizedTermsAndKeepsVowelMarks() {
        val text = "إِعدادات اللصق التدريجي"
        val result = highlightSettingsMatches(text, "الاعدادات لصق", Color.Blue)
        assertEquals(text, result.text)
        assertEquals(listOf("إِعدادات", "لصق"), result.spanStyles.map { text.substring(it.start, it.end) })
        assertTrue(result.spanStyles.all { it.item.color == Color.Blue })
    }

    @Test fun highlightsRepeatedCaseInsensitiveMatchesAndSurrogatePairs() {
        val text = "😀 Theme and THEME"
        val result = highlightSettingsMatches(text, "theme", Color.Red)
        assertEquals(listOf("Theme", "THEME"), result.spanStyles.map { text.substring(it.start, it.end) })
        assertTrue(highlightSettingsMatches(text, "unrelated", Color.Red).spanStyles.isEmpty())
        assertTrue(highlightSettingsMatches(text, "   ", Color.Red).spanStyles.isEmpty())
    }

    @Test fun highlightsDistinctWordsAndArabicArticleFallback() {
        val text = "مظهر التطبيق واللوحة"
        val result = highlightSettingsMatches(text, "المظهر اللوحة", Color.Magenta)
        assertEquals(listOf("مظهر", "اللوحة"), result.spanStyles.map { text.substring(it.start, it.end) })
    }

    @Test fun highlightContrastIsReadableOnLightAndDarkSurfaces() {
        val accent = Color(0xFF659BF5)
        listOf(Color.White to Color.Black, Color(0xFF111111) to Color.White).forEach { (surface, onSurface) ->
            val color = settingsMatchColor(accent, onSurface, surface)
            val light = maxOf(color.luminance(), surface.luminance())
            val dark = minOf(color.luminance(), surface.luminance())
            assertTrue((light + 0.05f) / (dark + 0.05f) >= 4.5f)
        }
    }

    @Test fun indexesEveryToolbarActionBotAndKeyboardLanguage() {
        ToolbarAction.entries.forEach { action ->
            assertTrue(settingsSearchEntries.any { it.id == "toolbar_${action.id}" && it.group == "toolbar" })
        }
        BuiltinBotAction.entries.forEach { action ->
            assertTrue(settingsSearchEntries.any { it.id == "bot_${action.id}" && it.group == "bots" })
        }
        KeyboardLanguage.entries.forEach { language ->
            assertTrue(settingsSearchEntries.any { it.id == "language_${language.code}" && it.group == "languages" })
        }
        assertEquals(settingsSearchEntries.size, settingsSearchEntries.map { it.id }.toSet().size)
    }

    @Test fun existingPageNamesRemainSearchable() {
        assertTrue(searchSettings("المظهر واللوحة").any { it.id == "page_theme" })
        assertTrue(searchSettings("الحافظة والقاموس").any { it.id == "page_clipboard" })
        assertTrue(searchSettings("Settings & AI").any { it.id == "page_ai" })
    }

    @Test fun findsPresetSavedThemeAndProfileByTheirNames() {
        val preset = KeyboardThemePresets.all.last()
        val saved = UserKeyboardTheme(id = "abc", name = "ثيم عملي", config = KeyboardThemeConfig())
        assertTrue(searchSettings(preset.nameEn).any { it.target == "preset:${preset.id}" })
        assertTrue(searchSettings("عملي", listOf(saved)).any { it.target == "user_theme:abc" })
        assertTrue(searchSettings("العائلة", keyboardProfiles = listOf("العائلة")).any { it.target == "profile:العائلة" })
        assertTrue(searchSettings("اللصق التدريجي").any { it.group == "paste" })
        assertTrue(searchSettings("حرف بحرف").any { it.id.startsWith("paste_mode_") })
        assertTrue(searchSettings("عملي", emptyList()).none { it.target == "user_theme:abc" })
    }
}
