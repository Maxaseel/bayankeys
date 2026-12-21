package com.example.bubble

import android.content.Context
import android.graphics.Rect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleSizeSettingsTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() { BubblePreferences.get(context).edit().clear().commit() }
    @After fun cleanup() { BubblePreferences.get(context).edit().clear().commit() }

    @Test fun customSizeUpdatesPreviewAndSurvivesReopening() {
        val prefs = BubblePreferences.get(context)
        // Values saved by the existing preset selector remain valid.
        prefs.edit().putInt(BubblePreferences.SIZE, 64).commit()
        var visible by mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                if (visible) Column(Modifier.verticalScroll(rememberScrollState())) {
                    BubbleSettingsCard(isAr = false, bots = emptyList(), openBots = {})
                }
            }
        }
        compose.onNodeWithText("Customize bubble").performClick()
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(64.dp)
        compose.onNodeWithTag("bubble_size_slider").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(95f) }
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(95.dp)
        compose.runOnIdle {
            assertEquals(95, prefs.getInt(BubblePreferences.SIZE, -1))
            visible = false
        }
        compose.runOnIdle { visible = true }
        compose.onNodeWithText("Customize bubble").performClick()
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(95.dp)
        compose.onNodeWithText("Small").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(48, prefs.getInt(BubblePreferences.SIZE, -1)) }
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(48.dp)
    }

    @Test fun corruptSizesAreClampedAndFitWithinTheScreen() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putInt(BubblePreferences.SIZE, 9999).commit()
        assertEquals(120, BubblePreferences.size(prefs))
        prefs.edit().putInt(BubblePreferences.SIZE, -10).commit()
        assertEquals(48, BubblePreferences.size(prefs))
        assertEquals(85, fitBubbleSize(120, Rect(20, 30, 105, 230)))
        assertEquals(70, fitBubbleSize(70, Rect(20, 30, 105, 230)))
    }
}
