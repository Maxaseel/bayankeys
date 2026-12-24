package com.example.ime

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ArabicDecorationMapsTest {
    @get:Rule val compose = createComposeRule()
    private fun json(): String = ApplicationProvider.getApplicationContext<Context>()
        .assets.open("arabic_decorations.json").bufferedReader(Charsets.UTF_8).use { it.readText() }

    @Test fun allStylesUseAll31SuppliedMappings() {
        val text = json()
        val supplied = JSONArray(text)
        val maps = ArabicTextDecorator.loadStyleMaps(text)
        assertEquals(42, supplied.length())
        val base = supplied.getJSONObject(0).getString("decoration_characters").split('-')
        assertEquals(31, base.size)
        for (id in 1..41) {
            val replacements = supplied.getJSONObject(id).getString("decoration_characters").split('-')
            assertEquals(31, replacements.size)
            base.forEachIndexed { index, source ->
                val result = ArabicTextDecorator.transform(source, id, emptyList(), styleMaps = maps)
                // Leading diacritics are attached to their own letter for correct rendering.
                val raw = replacements[index]
                val firstBase = raw.indexOfFirst { Character.getType(it) != Character.NON_SPACING_MARK.toInt() &&
                    Character.getType(it) != Character.COMBINING_SPACING_MARK.toInt() && Character.getType(it) != Character.ENCLOSING_MARK.toInt() }
                val expected = if (firstBase > 0) raw.substring(firstBase, firstBase + 1) + raw.substring(0, firstBase) + raw.substring(firstBase + 1) else raw
                assertEquals("style $id, source $source", expected, result)
            }
        }
    }

    @Test fun suppliedExamplesPreservePunctuationUnicodeAndCombiningMarks() {
        val maps = ArabicTextDecorator.loadStyleMaps(json())
        fun transform(text: String, id: Int) = ArabicTextDecorator.transform(text, id, emptyList(), styleMaps = maps)
        assertEquals("قـ,ـ", transform("ق", 2))
        assertEquals("سَّ", transform("س", 1))
        assertEquals("عْخٌ", transform("عخ", 19))
        assertEquals("4wyw", transform("ذؤئو", 11))
        assertEquals("2", transform("ء", 11))
        assertEquals("y e\u0301", transform("يَ e\u0301", 11))
        assertEquals("𐭦۬ߺ", transform("غ", 27))
        assertEquals("ضـ⁂\tـ", transform("ض", 39))
        assertEquals("ڡ\u0670ٮد\u0670", transform("فيذ", 41))
        assertEquals("ح\u0670", transform("خ", 41))
        assertEquals("ں\u0670", transform("ن", 41))
        assertEquals("ٺ", transform("ت", 41))
        assertEquals("س\u0670", transform("ش", 41))
        assertEquals("ط\u0670", transform("ظ", 41))
        assertEquals("ر\u0670", transform("ز", 41))
        assertEquals("لَآ", transform("ﻻ", 1))
        assertEquals("e\u0301 🙂 ٮ", transform("e\u0301 🙂 ي", 41))
        assertEquals("يَ e\u0301 🙂", ArabicTextDecorator.transform("يَ e\u0301 🙂", 41, emptyList(), enabled = false, styleMaps = maps))
        assertTrue(maps.getValue(41).containsKey("ؤ"))
    }

    @Test fun style41OmitsCombiningDotFromEveryMappedLetter() {
        val text = json()
        val source = JSONArray(text).getJSONObject(0).getString("decoration_characters").replace("-", "")
        val maps = ArabicTextDecorator.loadStyleMaps(text)
        fun transform(input: String) = ArabicTextDecorator.transform(input, 41, emptyList(), styleMaps = maps)

        assertFalse(transform(source).contains('\u0307'))
        assertEquals("ر\u0670".repeat(3), transform("ززز"))
        assertEquals("ر\u0670".repeat(3), transform("ڒ\u0307".repeat(3)))
        assertEquals("ٺ", transform("ت"))
        assertEquals("e\u0307", transform("e\u0307"))
    }

    @Test fun previewMatchesTheActualStyleOutput() {
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(panel = KeyboardPanel.TEXT_DECORATION, decorationStyleIndex = 1),
                    themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), isPreviewMode = false,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = {}, onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNode(hasText("زِّخَرفِّةّ آلَګتّآبِةّ", substring = true) and
            hasAnyAncestor(hasTestTag("decoration_item_1")), useUnmergedTree = true).assertExists()
    }
}
