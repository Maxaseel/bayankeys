package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppAppearanceScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun changesAndResetsAppFontSize() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            MaterialTheme {
                AppAppearanceScreen(false, ThemeMode.DARK, null, AppBackgroundStyle.WARM, true,
                    {}, {}, {}, fontScale = scale, onSetFontScale = { scale = it })
            }
        }
        compose.onNodeWithTag("app_font_scale").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1.25f) }
        compose.runOnIdle { assertEquals(1.25f, scale, 0.001f) }
        compose.onNodeWithTag("reset_app_font_scale").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1f, scale, 0.001f) }
    }

    @Test fun selectsModePresetBackgroundAndCustomColor() {
        var mode by mutableStateOf(ThemeMode.SYSTEM)
        var color by mutableStateOf<Long?>(null)
        var background by mutableStateOf(AppBackgroundStyle.WARM)
        compose.setContent {
            MaterialTheme {
                AppAppearanceScreen(false, mode, color, background, mode == ThemeMode.DARK,
                    { mode = it }, { color = it }, { background = it })
            }
        }
        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithTag("accent_ff4f8bff").performClick()
        compose.onNodeWithText("Black").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(ThemeMode.DARK, mode)
            assertEquals(0xFF4F8BFFL, color)
            assertEquals(AppBackgroundStyle.BLACK, background)
        }
        compose.onNodeWithTag("accent_custom").performScrollTo().performClick()
        compose.onNodeWithTag("accent_hex").performTextClearance()
        compose.onNodeWithTag("accent_hex").performTextInput("ABCDEF")
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertEquals(0xFFABCDEFL, color) }
    }
}
