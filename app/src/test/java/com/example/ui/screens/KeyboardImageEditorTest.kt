package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
class KeyboardImageEditorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun draggingMovesTheImageWithTheFingerForBothCropAndFit() {
        assertEquals(-0.2f, draggedImageOffset(0f, 30f, -300f), 0.001f)
        assertEquals(0.2f, draggedImageOffset(0f, 15f, 150f), 0.001f)
        assertEquals(0f, draggedImageOffset(0f, 30f, 0f), 0.001f)
        assertEquals(1f, draggedImageOffset(0.9f, 100f, 100f), 0.001f)
    }

    @Test fun controlsPreviewAndApplyWithoutChangingSavedOptionsUntilRequested() {
        var applied: KeyboardImageOptions? = null
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    KeyboardImageEditor(true, "file:///missing-image", KeyboardImageOptions(), Color.Black) { applied = it }
                }
            }
        }
        compose.onNodeWithContentDescription("التكبير").assertExists()
        compose.onNodeWithTag("keyboard_image_fit").performScrollTo().performClick()
        compose.onNodeWithTag("keyboard_image_zoom").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        compose.runOnIdle { assertEquals(null, applied) }
        compose.onNodeWithTag("keyboard_image_apply").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(KeyboardImageFit.FIT, applied?.fit)
            assertEquals(2f, applied!!.zoom, 0.01f)
        }
        compose.onNodeWithTag("keyboard_image_reset").performClick()
        compose.onNodeWithTag("keyboard_image_fit").performScrollTo().performClick()
        compose.onNodeWithTag("keyboard_image_apply").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1f, applied!!.zoom, 0.01f) }
    }
}
