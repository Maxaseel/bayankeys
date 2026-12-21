package com.example.bubble

import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.view.MotionEvent
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAccessibilityService
import org.robolectric.shadows.ShadowAccessibilityWindowInfo
import java.time.Duration
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleSizeOverlayTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() { BubblePreferences.get(context).edit().clear().commit() }
    @After fun cleanup() { BubblePreferences.get(context).edit().clear().commit() }

    @Config(qualifiers = "ar-ldrtl")
    @Test fun activeBubbleUpdatesSizeAndStaysOnTheChosenEdge() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true)
            .putBoolean(BubblePreferences.RIGHT, true)
            .putInt(BubblePreferences.SIZE, 56).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val viewField = service.javaClass.getDeclaredField("bubble").apply { isAccessible = true }
            val paramField = service.javaClass.getDeclaredField("bubbleParams").apply { isAccessible = true }
            val screenMethod = service.javaClass.getDeclaredMethod("screen").apply { isAccessible = true }
            val view = viewField.get(service) as TextView
            val params = paramField.get(service) as WindowManager.LayoutParams
            val frame = screenMethod.invoke(service) as android.graphics.Rect
            val initialHeight = params.height
            val tabWidth = params.width
            val expectedWidth = (10 * service.resources.displayMetrics.density).roundToInt()
            assertEquals(expectedWidth, tabWidth)
            assertTrue(tabWidth < initialHeight)
            assertEquals("", view.text.toString())

            prefs.edit().putInt(BubblePreferences.SIZE, 95).commit()
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            service.onConfigurationChanged(Configuration(service.resources.configuration))

            assertTrue(params.height > initialHeight)
            assertEquals(tabWidth, params.width)
            prefs.edit().putBoolean(BubblePreferences.RIGHT, false).putInt(BubblePreferences.SIZE, 120).commit()
            assertEquals(frame.left, params.x)
            assertEquals(tabWidth, params.width)
            prefs.edit().putBoolean(BubblePreferences.RIGHT, true).putInt(BubblePreferences.SIZE, 95).commit()
            assertEquals(frame.right - params.width, params.x)
            assertSame(view, viewField.get(service))
            assertEquals(95, BubblePreferences.size(prefs))

            assertTrue(view.performClick())
            val panelField = service.javaClass.getDeclaredField("panel").apply { isAccessible = true }
            assertNotNull(panelField.get(service))
            view.performClick()
            assertNull(panelField.get(service))

            fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }
            val tabBounds = listOf(params.x, params.y, params.width, params.height)
            val y = params.y + params.height / 2f
            val start = params.x + params.width / 2f
            val end = frame.centerX().toFloat() + 25
            fun touch(action: Int, x: Float) {
                val event = MotionEvent.obtain(0L, 20L, action, x, y, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            touch(MotionEvent.ACTION_DOWN, start)
            touch(MotionEvent.ACTION_UP, start)
            assertNotNull(panelField.get(service))
            assertEquals("DOCKED", field("state").get(service).toString())
            view.performClick()
            touch(MotionEvent.ACTION_DOWN, start)
            touch(MotionEvent.ACTION_MOVE, start - service.resources.displayMetrics.density.roundToInt())
            assertEquals("DRAG_LENS", field("state").get(service).toString()) // Same event time, no hold.
            assertNotEquals(tabBounds[0], params.x)
            touch(MotionEvent.ACTION_MOVE, end)
            assertSame(view, viewField.get(service))
            assertEquals(tabWidth, params.width)
            assertEquals(tabBounds[3], params.height)
            assertNotEquals(tabBounds[0], params.x)
            assertNotEquals(tabBounds[1], params.y)
            assertEquals("⌕", view.text.toString())
            assertTrue(params.y + params.height < y)
            val targetX = params.x + params.width / 2
            val targetY = params.y + params.height / 2
            assertEquals(targetX, field("dragX").getInt(service))
            assertEquals(targetY, field("dragY").getInt(service))
            assertNotEquals(y.toInt(), targetY)

            val target = Rect(targetX - 20, targetY - 8, targetX + 20, targetY + 8)
            val node = AccessibilityNodeInfo().apply {
                packageName = "example.reader"
                isVisibleToUser = true
                setBoundsInScreen(target)
                text = "Target line"
            }
            val window = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
                setType(AccessibilityWindowInfo.TYPE_APPLICATION)
                setBoundsInScreen(frame)
                setFocused(true)
                setRoot(node)
            }
            Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window))
            touch(MotionEvent.ACTION_UP, end)
            assertEquals("", view.text.toString())
            val expectedY = (targetY - tabBounds[3] / 2).coerceIn(frame.top, frame.bottom - tabBounds[3])
            assertEquals(expectedY, params.y)
            assertEquals("LOADING_INLINE", field("state").get(service).toString())
            val inline = field("inlineView").get(service) as TextView
            val inlineParams = inline.layoutParams as WindowManager.LayoutParams
            assertEquals(target.left, inlineParams.x)
            assertEquals(target.top, inlineParams.y)
            assertEquals("", inline.text.toString())
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
            assertEquals("RESULT_INLINE", field("state").get(service).toString())
            assertEquals("Target line", inline.text.toString())
            assertEquals(frame.right - tabWidth, params.x)
            assertEquals(expectedY, params.y)
            assertEquals(tabWidth, params.width)
            assertTrue(prefs.getBoolean(BubblePreferences.RIGHT, false))
            assertNull(panelField.get(service))
            val outside = MotionEvent.obtain(0L, 20L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            try { inline.dispatchTouchEvent(outside) } finally { outside.recycle() }
            assertEquals("DOCKED", field("state").get(service).toString())
            assertNull(field("inlineView").get(service))
            assertSame(view, viewField.get(service))

            touch(MotionEvent.ACTION_DOWN, params.x + tabWidth / 2f)
            touch(MotionEvent.ACTION_MOVE, frame.left + 30f)
            val cancelY = (field("dragY").getInt(service) - params.height / 2)
                .coerceIn(frame.top, frame.bottom - params.height)
            touch(MotionEvent.ACTION_CANCEL, 0f)
            assertEquals(cancelY, params.y)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(160))
            assertEquals(frame.left, params.x)
            assertEquals(cancelY, params.y)
            assertEquals(tabWidth, params.width)
            assertNull(field("inlineView").get(service))

            service.onUnbind(null)
            assertNull(viewField.get(service))
            assertNull(paramField.get(service))
            prefs.edit().putInt(BubblePreferences.SIZE, 100).commit()
            assertNull(viewField.get(service))
        } finally {
            controller.destroy()
        }
    }
    @Test fun bubbleLensAndToolsAllowScreenshotsByDefault() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun connect() = service.javaClass.getDeclaredMethod("onServiceConnected")
            .apply { isAccessible = true }.invoke(service)
        fun window(name: String): View = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service) as View
        fun assertAllowsScreenshots(view: View) {
            val params = view.layoutParams as WindowManager.LayoutParams
            assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
            assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_SECURE)
        }
        try {
            connect()
            val bubble = window("bubble") as TextView
            assertEquals("", bubble.text.toString())
            assertAllowsScreenshots(bubble)

            prefs.edit().putInt(BubblePreferences.SIZE, 110).commit()
            connect()
            assertSame(bubble, window("bubble"))
            assertAllowsScreenshots(bubble)

            assertTrue(bubble.performClick())
            val panel = window("panel")
            assertAllowsScreenshots(panel)
            bubble.performClick()
            for ((action, x) in listOf(MotionEvent.ACTION_DOWN to 270f, MotionEvent.ACTION_MOVE to 120f)) {
                val event = MotionEvent.obtain(0L, 20L, action, x, 150f, 0)
                try { bubble.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            assertSame(bubble, window("bubble"))
            assertAllowsScreenshots(bubble)

            service.onUnbind(null)
            connect()
            val reconnectedBubble = window("bubble")
            assertAllowsScreenshots(reconnectedBubble)
            assertTrue(reconnectedBubble.performClick())
            assertAllowsScreenshots(window("panel"))
        } finally {
            controller.destroy()
        }
    }

    @Test fun dockedBubblePulsesOnceOnEditorEntryAndNeverForPassword() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        val serviceShadow = Shadow.extract<ShadowAccessibilityService>(service)
        val window = AccessibilityWindowInfo.obtain()
        val shadowWindow = Shadow.extract<ShadowAccessibilityWindowInfo>(window)
        shadowWindow.setType(AccessibilityWindowInfo.TYPE_APPLICATION)
        shadowWindow.setFocused(true)
        fun focus(editable: Boolean, password: Boolean = false, event: Int = AccessibilityEvent.TYPE_VIEW_FOCUSED) {
            val node = AccessibilityNodeInfo().apply {
                packageName = "example.editor"
                isEditable = editable
                isFocused = true
                isVisibleToUser = true
                isPassword = password
            }
            AccessibilityNodeInfo::class.java.getMethod("setSealed", Boolean::class.javaPrimitiveType).invoke(node, true)
            shadowWindow.setRoot(node)
            serviceShadow.setWindows(listOf(window))
            service.onAccessibilityEvent(AccessibilityEvent.obtain(event))
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(80))
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val tab = field("bubble") as TextView
            val params = tab.layoutParams as WindowManager.LayoutParams
            val originalSize = params.width to params.height
            assertTrue(params.width < params.height)
            focus(editable = true, password = true)
            assertNull(field("focusPulse"))

            focus(editable = true)
            val firstPulse = field("focusPulse")
            assertNotNull(firstPulse)
            assertEquals(originalSize, params.width to params.height)
            assertEquals("", tab.text.toString())
            assertNull(field("panel"))

            focus(editable = true, event = AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED)
            focus(editable = true)
            assertSame(firstPulse, field("focusPulse"))

            focus(editable = false)
            assertNull(field("focusPulse"))
            focus(editable = true)
            assertNotNull(field("focusPulse"))
            assertNotSame(firstPulse, field("focusPulse"))
        } finally {
            controller.destroy()
        }
    }

    @Test
    @Config(sdk = [34])
    fun emptyAccessibilityHitStartsInlineOcrButProtectedHitDoesNot() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        val area = Rect(0, 0, 300, 500)
        val root = AccessibilityNodeInfo().apply {
            packageName = "example.reader"
            isVisibleToUser = true
            setBoundsInScreen(area)
        }
        val window = AccessibilityWindowInfo.obtain()
        Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
            setId(9)
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setFocused(true)
            setBoundsInScreen(area)
            setRoot(root)
        }
        Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window))
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val drop = service.javaClass.getDeclaredMethod("inspectDrop", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            root.isPassword = true
            drop.invoke(service, 140, 180)
            assertNull(field("ocrWork"))
            assertNull(field("inlineView"))
            root.isPassword = false
            drop.invoke(service, 140, 180)
            assertNotNull(field("ocrWork"))
            assertNotNull(field("inlineView"))
            assertEquals("LOADING_INLINE", field("state").toString())
            // Cancel before the scheduled screenshot, so no real screen or OCR is needed in this test.
            (field("inlineView") as View).performClick()
            assertNull(field("ocrWork"))
            assertNull(field("inlineView"))
        } finally {
            controller.destroy()
        }
    }

}
