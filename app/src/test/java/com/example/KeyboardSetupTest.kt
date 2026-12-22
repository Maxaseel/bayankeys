package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.ImeStatus
import com.example.ui.screens.KeyboardActivationCard
import com.example.ui.screens.KeyboardSetupPrompt
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeyboardSetupTest {
    @get:Rule val compose = createComposeRule()

    @Before fun clearPromptState() {
        ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("keyboard_setup", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun firstLaunchOffersEnableAndDoesNotPromptAgainAfterAcknowledgement() {
        var mounted by mutableStateOf(true)
        var enabled = 0
        var selected = 0
        compose.setContent {
            MaterialTheme {
                if (mounted) KeyboardSetupPrompt(false, ImeStatus(), { enabled++ }, { selected++ })
            }
        }
        compose.onNodeWithText("Welcome to Bayan Keys").assertExists()
        compose.onNodeWithText("Enable keyboard").performClick()
        compose.runOnIdle { assertEquals(1, enabled); assertEquals(0, selected); mounted = false }
        compose.waitForIdle()
        compose.runOnIdle { mounted = true }
        compose.onNodeWithText("Welcome to Bayan Keys").assertDoesNotExist()
    }

    @Test fun enabledKeyboardPromptOpensSelectorAndActiveKeyboardHasNoPrompt() {
        var status by mutableStateOf(ImeStatus(isEnabled = true))
        var selected = 0
        compose.setContent {
            MaterialTheme { KeyboardSetupPrompt(false, status, {}, { selected++ }) }
        }
        compose.onNodeWithText("Select keyboard").performClick()
        compose.runOnIdle { assertEquals(1, selected); status = ImeStatus(true, true) }
        compose.onNodeWithText("Welcome to Bayan Keys").assertDoesNotExist()
    }

    @Test fun alreadySelectedKeyboardDoesNotShowFirstLaunchPrompt() {
        compose.setContent {
            MaterialTheme { KeyboardSetupPrompt(false, ImeStatus(true, true), {}, {}) }
        }
        compose.onNodeWithText("Welcome to Bayan Keys").assertDoesNotExist()
    }

    @Test fun activationCardGuidesThroughBothSteps() {
        var status by mutableStateOf(ImeStatus())
        var enabled = 0
        var selected = 0
        compose.setContent {
            MaterialTheme { KeyboardActivationCard(false, status, false, { enabled++ }, { selected++ }, {}) }
        }
        compose.onNodeWithTag("pick_ime_button").assertIsNotEnabled()
        compose.onNodeWithTag("enable_ime_button").performClick()
        compose.runOnIdle { assertEquals(1, enabled); status = ImeStatus(isEnabled = true) }
        compose.onNodeWithTag("pick_ime_button").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, selected); status = ImeStatus(true, true) }
        compose.onNodeWithText("Bayan Keys is enabled, selected, and ready to use.").assertExists()
    }
}
