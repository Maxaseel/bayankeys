package com.example.ui.screens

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
