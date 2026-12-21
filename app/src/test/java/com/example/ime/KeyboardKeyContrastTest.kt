package com.example.ime

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardToolbarButtonStyle
import com.example.data.model.NumberRowStyle
import com.example.data.model.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardKeyContrastTest {
    @get:Rule val compose = createComposeRule()

    private fun contrast(foreground: Color, background: Color): Float {
        val a = foreground.compositeOver(background).luminance()
        val b = background.luminance()
        return (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
    }

    private fun config(accent: Long, background: Long, shape: KeyButtonShape) = KeyboardThemeConfig(
        themeMode = ThemeMode.CUSTOM, backgroundArgb = background, textArgb = 0xFFFFFFFF,
        accentArgb = accent, keyArgb = 0xFF303136, specialKeyArgb = 0xFF303136, keyShape = shape
    )

    @Test fun everyKeyKeepsContrastWithWhiteAndOtherAccentsIncludingPressedAndCaps() {
        val accents = listOf(0xFFFFFFFF, 0xFF000000, 0xFFFFE27A, 0xFF659BF5)
        val backgrounds = listOf(0xFF202024, 0xFFF5F5F5)
        for (accent in accents) for (background in backgrounds) for (shape in listOf(KeyButtonShape.ROUNDED, KeyButtonShape.NO_BACKGROUND)) {
            val palette = config(accent, background, shape).resolvePalette(false)
            for (kind in KeyKind.entries) for (pressed in listOf(false, true)) for (caps in listOf(false, true)) {
                val spec = KeySpec(if (kind == KeyKind.SHIFT) "⇧" else "A", kind = kind)
                val colors = resolveKeyboardKeyColors(spec, palette, isShifted = caps, isCapsLocked = caps, isPressed = pressed)
                val effectiveBackground = colors.background.compositeOver(palette.background)
                assertTrue("$kind accent=$accent background=$background shape=$shape pressed=$pressed caps=$caps",
                    contrast(colors.foreground, effectiveBackground) >= 4.5f)
            }
        }
    }

    @Test fun previewAndLiveKeyboardRenderDarkSymbolOnWhiteAccent() {
        var preview by mutableStateOf(true)
        val theme = config(0xFFFFFFFF, 0xFF202024, KeyButtonShape.ROUNDED)
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(activeLanguage = KeyboardLanguage.ARABIC),
                    themeConfig = theme, sizeConfig = KeyboardSizeConfig(), clipboardItems = emptyList(),
                    isPreviewMode = preview, onKeyText = {}, onBackspace = {}, onShiftToggle = {},
                    onSymbolsToggle = {}, onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {},
                    onProofreadClick = {}, onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                    onPanelChange = {}, onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {},
                    onOpenSettings = {}
                )
            }
        }
        fun assertRenderedSymbol() {
            val label = KeyboardLayouts.bottomRow(KeyboardLanguage.ARABIC, KeyboardLayer.LETTERS).first().label
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertTrue("rendered symbol should contrast with white", contrast(layouts.single().layoutInput.style.color, Color.White) >= 4.5f)
            compose.onNodeWithContentDescription("Backspace").assertExists()
            compose.onNodeWithContentDescription("Enter").assertExists()
        }
        assertRenderedSymbol()
        compose.runOnIdle { preview = false }
        assertRenderedSymbol()
    }
    @Test fun themeCircleToolbarContrastWithWhiteAndColoredAccents() {
        for (accent in listOf(0xFFFFFFFF, 0xFF000000, 0xFF659BF5, 0xFFFFE27A)) {
            val palette = config(accent, 0xFF202024, KeyButtonShape.ROUNDED).resolvePalette(false)
            for (active in listOf(false, true)) {
                val foreground = toolbarStyleContentColor(KeyboardToolbarButtonStyle.THEME_CIRCLES, palette, active = active)
                assertTrue("accent=$accent active=$active", contrast(foreground, palette.accent) >= 4.5f)
            }
        }
    }

    @Test fun toolbarSelectedOptionsAreReadableOnWhiteAccent() {
        val theme = config(0xFFFFFFFF, 0xFF202024, KeyButtonShape.ROUNDED)
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = KeyboardUiState(panel = KeyboardPanel.TOOLBAR_CUSTOMIZE),
                    themeConfig = theme,
                    sizeConfig = KeyboardSizeConfig(showNumberRow = true, numberRowStyle = NumberRowStyle.WESTERN,
                        toolbarButtonStyle = KeyboardToolbarButtonStyle.THEME_CIRCLES),
                    clipboardItems = emptyList(), isPreviewMode = true,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                    onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        for (label in listOf("الشريط والأرقام", NumberRowStyle.WESTERN.labelAr)) {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertTrue("selected option $label must contrast with white", contrast(layouts.single().layoutInput.style.color, Color.White) >= 4.5f)
        }
        compose.onNodeWithContentDescription("Clipboard").assertExists()
    }

}
