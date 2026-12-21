package com.example.bubble

import android.graphics.Rect
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleTextTest {
    @Test fun lensCapturesOnlyTextUnderItsCenter() {
        val node = textNode("مرحبا 🌍")
        val captured = node.captureAt(25, 25)
        assertEquals("مرحبا 🌍", captured?.text)
        assertFalse(captured!!.canApply)
        assertNull(node.captureAt(99, 99))
        node.isVisibleToUser = false
        assertNull(node.captureAt(25, 25))
    }

    @Test fun lensSkipsPasswordInputsAndSensitiveNodes() {
        val node = textNode("excluded")
        node.isPassword = true
        assertNull(node.captureAt(25, 25))
        node.isPassword = false
        node.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        assertNull(node.captureAt(25, 25))
        node.inputType = InputType.TYPE_CLASS_TEXT
        node.isAccessibilityDataSensitive = true
        assertNull(node.captureAt(25, 25))
    }

    @Test fun applyPreservesSurroundingTextAndRejectsStaleEdits() {
        val source = "قبل 🌍 بعد"
        val selected = bubbleSelection(source, 6, 4)
        assertEquals("🌍", source.substring(selected))
        assertEquals("قبل العالم بعد", bubbleReplacement(source, source, selected, selected, "العالم"))
        assertNull(bubbleReplacement(source, "edited", selected, selected, "العالم"))
        assertNull(bubbleReplacement(source, source, selected, source.indices, "العالم"))
        assertEquals("مرحبا", bubbleReplacement(source, source, source.indices, bubbleSelection(source, 2, 2), "مرحبا"))
    }

    @Test fun nearestEdgeUsesTheUsableFrameEvenWithAnInset() {
        val screen = Rect(80, 24, 1080, 840)
        assertFalse(snapBubbleRight(579, screen))
        assertTrue(snapBubbleRight(580, screen))
    }

    private fun textNode(value: String) = AccessibilityNodeInfo().apply {
        packageName = "example.editor"
        text = value
        isVisibleToUser = true
        setBoundsInScreen(Rect(10, 10, 90, 90))
    }
}
