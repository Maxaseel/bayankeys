package com.example.bubble

import android.graphics.Rect
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import org.robolectric.shadows.ShadowAccessibilityWindowInfo
import android.widget.EditText
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAccessibilityNodeInfo

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleTextTest {
    @Test fun imageAndOrdinaryTextOnSameScreenAreIndependentLensTargets() {
        val picture = Rect(20, 100, 220, 250)
        val root = textNode("Window title").apply { setBoundsInScreen(Rect(0, 0, 400, 600)) }
        val title = textNode("Header").apply { setBoundsInScreen(Rect(20, 10, 180, 50)) }
        val image = textNode("").apply {
            className = "android.widget.ImageView"
            contentDescription = "Photo"
            setBoundsInScreen(picture)
        }
        val partial = textNode("Hello").apply { setBoundsInScreen(Rect(30, 110, 70, 130)) }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).apply {
            addChild(title)
            addChild(image)
            addChild(partial)
        }

        val ordinary = root.bubbleHitAt(25, 25) as BubbleHit.Text
        assertEquals("Header", ordinary.capture.text)
        assertNull(ordinary.visualBounds)
        val visual = root.bubbleHitAt(100, 140) as BubbleHit.Text
        assertEquals(picture, visual.visualBounds)
        root.text = null
        assertEquals(BubbleHit.Visual(picture), root.bubbleHitAt(100, 140))
        val complete = opticalLine("Hello مرحبًا", Rect(10, 10, 120, 30), 200, 150, picture)!!
        val repeatedElsewhere = opticalLine("Hello", Rect(10, 80, 60, 100), 200, 150, picture)!!
        val duplicate = opticalLine("Hello", Rect(10, 10, 50, 30), 200, 150, picture)!!
        val accessibility = root.lensTextIn(picture)
        assertEquals(listOf("Hello"), accessibility.map { it.text })
        assertEquals(accessibility, mergeLensText(accessibility, listOf(duplicate)))
        assertEquals(listOf(complete, repeatedElsewhere), mergeLensText(accessibility, listOf(complete, repeatedElsewhere)))
        assertEquals(Rect(30, 110, 140, 130), complete.bounds)
    }

    @Test fun ocrAreaRejectsProtectedContentAndInvalidWindowGeometry() {
        val root = textNode("").apply { setBoundsInScreen(Rect(100, 200, 500, 600)) }
        val sensitive = textNode("").apply {
            setBoundsInScreen(Rect(300, 250, 400, 310))
            isPassword = true
        }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).addChild(sensitive)
        val clearArea = Rect(110, 220, 250, 320)
        val window = Rect(100, 200, 500, 600)
        assertTrue(root.allowsOcrIn(clearArea))
        assertFalse(root.allowsOcrIn(Rect(280, 240, 390, 300)))
        assertEquals(Rect(10, 20, 150, 120), com.example.ocr.ocrBitmapCrop(clearArea, window, 400, 400))
        assertEquals(Rect(20, 40, 300, 240), com.example.ocr.ocrBitmapCrop(clearArea, window, 800, 800))
        assertNull(com.example.ocr.ocrBitmapCrop(clearArea, window, 400, 300))
        assertNull(com.example.ocr.ocrBitmapCrop(Rect(0, 0, 200, 250), window, 400, 400))
    }

    @Test fun dragPreviewStaysOnTheSideOfTheLensAwayFromTheFinger() {
        fun top(lens: Float, finger: Float) =
            bubbleLensPreviewTop(lens, 20f, finger, 24f, 360f, 4f, 40f)
        assertEquals(112f, top(160f, 198f), 0f)
        assertEquals(184f, top(160f, 122f), 0f)
        // Dragging toward the top leaves no room above the lens.
        assertEquals(92f, top(20f, 52f), 0f)
        // The lens can stay above the finger and still hit the lower bound.
        assertEquals(292f, top(340f, 360f), 0f)
    }

    @Test fun visibleWindowCollectsNestedTextInScreenOrderWithoutReadingPrivateBranches() = kotlinx.coroutines.runBlocking {
        val host = EditText(ApplicationProvider.getApplicationContext())
        var id = 0
        fun textNode(value: String) = AccessibilityNodeInfo.obtain(host, ++id).apply {
            packageName = "example.editor"
            text = value
            isVisibleToUser = true
            setBoundsInScreen(Rect(10, 10, 90, 90))
        }
        fun AccessibilityNodeInfo.child(node: AccessibilityNodeInfo) {
            Shadow.extract<ShadowAccessibilityNodeInfo>(this).addChild(node)
        }
        val root = textNode("merged sensitive label").apply { className = "android.webkit.WebView" }
        val list = textNode("first second").apply {
            className = "androidx.recyclerview.widget.RecyclerView"
            isScrollable = true
        }
        root.child(list)
        list.child(textNode("first").apply { className = "android.widget.TextView" })
        list.child(textNode("second").apply { setBoundsInScreen(Rect(110, 10, 200, 90)) })
        val long = "ن".repeat(13_000)
        root.child(textNode(long).apply { setBoundsInScreen(Rect(10, 200, 200, 300)) })
        root.child(textNode("").apply {
            className = "android.view.View"
            contentDescription = "virtual label"
            setBoundsInScreen(Rect(10, 100, 200, 150))
        })
        root.child(textNode("").apply {
            className = "android.widget.ImageButton"
            contentDescription = "icon"
        })
        root.child(textNode("secret").apply { isPassword = true })
        root.child(textNode("hidden").apply { isVisibleToUser = false })
        root.child(textNode("").apply {
            isEditable = true
            hintText = "Write here"
            setBoundsInScreen(Rect(10, 160, 200, 190))
        })
        val blocks = root.visibleTextBlocks()
        assertEquals(listOf("first", "second", "virtual label", "Write here", long), blocks.map { it.text })
        assertEquals(Rect(110, 10, 200, 90), blocks[1].bounds)
    }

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

    @Test fun protectedDescendantCannotFallBackToItsContainerText() {
        val root = textNode("container text")
        val password = textNode("synthetic secret").apply { isPassword = true }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).addChild(password)
        assertNull(root.captureAt(25, 25))
    }

    @Test fun focusedVirtualEditorAppliesOnlyToUnchangedNonPrivateSelection() {
        val root = textNode("").apply { className = "android.webkit.WebView" }
        val editor = AccessibilityNodeInfo.obtain(EditText(ApplicationProvider.getApplicationContext()), 7).apply {
            packageName = "example.editor"
            text = "hello world"
            isVisibleToUser = true
            className = "android.widget.EditText"
            isEditable = true
            isEnabled = true
            isFocused = true
            setTextSelection(6, 11)
            addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT)
        }
        val rootShadow = Shadow.extract<ShadowAccessibilityNodeInfo>(root)
        rootShadow.addChild(editor)
        AccessibilityNodeInfo::class.java.getMethod("setSealed", Boolean::class.javaPrimitiveType).invoke(root, true)
        val editorShadow = Shadow.extract<ShadowAccessibilityNodeInfo>(editor)
        editorShadow.setOnPerformActionListener { _, _ -> true }
        val capture = checkNotNull(root.captureEditor())
        assertEquals("world", capture.text)
        assertTrue(capture.canApply)
        assertTrue(capture.isCurrentSource(root))
        val undo = checkNotNull(capture.applyWithUndo(root, "there"))
        assertEquals("hello there", editorShadow.performedActionsWithArgs.single().second
            .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
        editor.text = "user edited"
        assertFalse(undo(root))
        editor.text = "hello there"
        editor.isPassword = true
        assertFalse(undo(root))
        editor.isPassword = false
        assertTrue(undo(root))
        assertEquals("hello world", editorShadow.performedActionsWithArgs.last().second
            .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
        editor.text = "hello world"
        editor.isPassword = true
        assertFalse(capture.isCurrentSource(root))
        assertFalse(capture.applyTo(root, "there"))
        assertNull(root.captureEditor())
        assertEquals(2, editorShadow.performedActions.size)
    }

    @Test fun recognizesVirtualInputWithoutEditableFlagButDoesNotWriteOrReadHints() {
        val root = textNode("")
        val editor = textNode("draft text").apply {
            isEnabled = true
            isFocused = true
            isEditable = false
            className = "android.view.View"
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT)
            setTextSelection(6, 10)
        }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).addChild(editor)
        AccessibilityNodeInfo::class.java.getMethod("setSealed", Boolean::class.javaPrimitiveType).invoke(root, true)

        val capture = checkNotNull(root.captureEditor())
        assertEquals("text", capture.text)
        assertFalse(capture.canApply)
        assertFalse(capture.applyTo(root, "replacement"))
        assertEquals(BubbleDragMode.EDITOR, root.dragModeAt(25, 25))
        assertEquals("text", root.captureAt(25, 25)?.text)

        editor.isShowingHintText = true
        assertTrue(root.hasFocusedBubbleEditor())
        assertNull(root.captureEditor())
        assertNull(root.captureAt(25, 25))

        editor.isShowingHintText = false
        editor.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        assertFalse(root.hasFocusedBubbleEditor())
        assertNull(root.captureEditor())
        assertEquals(BubbleDragMode.BLOCKED, root.dragModeAt(25, 25))
    }

    @Test fun dockedKeyboardMovesBubbleWithoutRewritingItsAnchor() {
        val screen = Rect(28, 24, 952, 760)
        val keyboard = Rect(0, 490, 980, 800)
        val available = bubbleFrameAboveKeyboard(screen, keyboard)
        assertEquals(Rect(28, 24, 952, 490), available)
        assertEquals(370, bubbleDockY(available, 120, 1f))
        assertEquals(640, bubbleDockY(screen, 120, 1f))
        assertEquals(screen, bubbleFrameAboveKeyboard(screen, Rect(240, 520, 640, 720)))
    }

    @Test fun draggingChoosesFocusedEditorAtPointerOtherwiseStaticText() {
        val root = textNode("").apply { setBoundsInScreen(Rect(0, 0, 200, 100)) }
        val editor = textNode("editable").apply {
            isEditable = true
            isFocused = true
            isEnabled = true
            addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT)
        }
        val label = textNode("label").apply { setBoundsInScreen(Rect(100, 0, 190, 90)) }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).apply { addChild(editor); addChild(label) }
        assertEquals(BubbleDragMode.EDITOR, root.dragModeAt(25, 25))
        assertTrue(checkNotNull(root.captureAt(25, 25)).canApply)
        assertEquals(BubbleDragMode.LENS, root.dragModeAt(120, 25))
        assertEquals("label", root.captureAt(120, 25)?.text)
        assertNull(root.captureAt(195, 25))

        editor.isPassword = true
        assertEquals(BubbleDragMode.BLOCKED, root.dragModeAt(25, 25))
        assertNull(root.captureAt(25, 25))
        assertEquals("label", root.captureAt(120, 25)?.text)
    }

    @Test fun bubbleSnapKeepsReleaseHeightAndReservesInsetAndHandleWidth() {
        val frame = Rect(32, 28, 948, 744)
        val left = bubbleSnap(frame, 10, 70, 200, 390)
        val right = bubbleSnap(frame, 10, 70, 810, 390)
        assertEquals(32, left.targetX)
        assertEquals(938, right.targetX)
        assertEquals(355, left.y)
        assertEquals(left.y, right.y)
        assertEquals(28, bubbleSnap(frame, 10, 70, 60, 30).y)
        assertEquals(674, bubbleSnap(frame, 10, 70, 810, 742).y)
    }

    @Test fun deepDescriptionWinsOverParentTextAndDistinguishesProtectedHits() {
        val root = textNode("parent").apply { setBoundsInScreen(Rect(0, 0, 160, 160)) }
        val child = textNode("").apply { contentDescription = "deep text" }
        Shadow.extract<ShadowAccessibilityNodeInfo>(root).addChild(child)
        assertEquals("deep text", root.captureAt(25, 25)?.text)
        assertEquals("parent", root.captureAt(140, 140)?.text)

        val empty = textNode("").apply { setBoundsInScreen(Rect(0, 0, 160, 160)) }
        val password = textNode("protected").apply { isPassword = true }
        Shadow.extract<ShadowAccessibilityNodeInfo>(empty).addChild(password)
        assertEquals(BubbleHit.Empty, empty.bubbleHitAt(100, 25))
        assertEquals(BubbleHit.Blocked, empty.bubbleHitAt(25, 25))
    }

    @Test fun windowRoutingSkipsBubbleAndFindsNonFocusedApplicationUnderPoint() {
        fun window(id: Int, layer: Int, type: Int, pkg: String, bounds: Rect): AccessibilityWindowInfo =
            AccessibilityWindowInfo.obtain().apply {
                Shadow.extract<ShadowAccessibilityWindowInfo>(this).apply {
                    setId(id)
                    setLayer(layer)
                    setType(type)
                    setBoundsInScreen(bounds)
                    setRoot(textNode(pkg).apply { packageName = pkg })
                }
            }

        val area = Rect(0, 0, 100, 100)
        val reader = window(1, 1, AccessibilityWindowInfo.TYPE_APPLICATION, "reader.other", area)
        val second = window(2, 2, AccessibilityWindowInfo.TYPE_APPLICATION, "reader.right", Rect(100, 0, 200, 100))
        val overlay = window(3, 3, AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY, "bayan", area)
        assertEquals(1, bubbleWindowAt(listOf(second, overlay, reader), 25, 25)?.id)
        assertEquals(2, bubbleWindowAt(listOf(second, overlay, reader), 125, 25)?.id)
        val own = window(4, 4, AccessibilityWindowInfo.TYPE_APPLICATION, "bayan", area)
        assertEquals(4, bubbleWindowAt(listOf(own, overlay, reader), 25, 25)?.id)
        val protected = window(5, 5, AccessibilityWindowInfo.TYPE_APPLICATION, "com.android.settings", area)
        assertNull(bubbleWindowAt(listOf(protected, own, overlay, reader), 25, 25))
        val keyboard = window(6, 6, AccessibilityWindowInfo.TYPE_INPUT_METHOD, "bayan", area)
        assertNull(bubbleWindowAt(listOf(keyboard, own, overlay, reader), 25, 25))
    }

    private fun textNode(value: String) = AccessibilityNodeInfo().apply {
        packageName = "example.editor"
        text = value
        isVisibleToUser = true
        setBoundsInScreen(Rect(10, 10, 90, 90))
    }
}
