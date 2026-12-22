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
            assertEquals(params.width, params.height)
            assertEquals((38 * service.resources.displayMetrics.density).roundToInt(), params.width)
            assertEquals("عدسة النص", view.contentDescription.toString())
            assertEquals(android.graphics.Color.TRANSPARENT,
                (view.background as android.graphics.drawable.ColorDrawable).color)
            assertSame(view, viewField.get(service))
            assertNotEquals(tabBounds[0], params.x)
            touch(MotionEvent.ACTION_MOVE, end)
            assertSame(view, viewField.get(service))
            assertTrue(params.width > tabWidth)
            assertEquals(params.width, params.height)
            assertNotEquals(tabBounds[0], params.x)
            assertNotEquals(tabBounds[1], params.y)
            assertEquals("", view.text.toString())
            assertEquals("عدسة النص", view.contentDescription.toString())
            assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_SECURE)
            assertNotNull(field("pulse").get(service))
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(121))
            assertNull(field("pulse").get(service))
            touch(MotionEvent.ACTION_MOVE, end)
            assertNotNull(field("pulse").get(service))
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
            assertNull(field("pulse").get(service))
            assertEquals("", view.text.toString())
            assertNotEquals("عدسة النص", view.contentDescription.toString())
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
            val cancelY = (field("dragY").getInt(service) - tabBounds[3] / 2)
                .coerceIn(frame.top, frame.bottom - tabBounds[3])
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
    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun dragLensDrawsGlassAndHandleWithoutSquareBackground() {
        val type = Class.forName("com.example.bubble.AiBubbleService\$DragLensView")
        val constructor = type.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }
        val lens = constructor.newInstance(context) as TextView
        type.getDeclaredMethod("setLensVisible", Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }.invoke(lens, true)
        type.getDeclaredMethod("setLensColor", Int::class.javaPrimitiveType)
            .apply { isAccessible = true }.invoke(lens, android.graphics.Color.BLUE)
        val spec = View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY)
        lens.measure(spec, spec)
        lens.layout(0, 0, 100, 100)
        val bitmap = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            lens.draw(android.graphics.Canvas(bitmap))
            assertEquals(0, android.graphics.Color.alpha(bitmap.getPixel(0, 0)))
            assertTrue(android.graphics.Color.alpha(bitmap.getPixel(50, 50)) > 0)
            val handle = bitmap.getPixel(85, 85)
            assertTrue(android.graphics.Color.alpha(handle) > 0)
            assertTrue(android.graphics.Color.blue(handle) > android.graphics.Color.red(handle))
        } finally {
            bitmap.recycle()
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

    @Test fun translationChoosesLanguageThenShowsProviderReply() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true)
            .putStringSet(BubblePreferences.TOOLS, setOf("translate")).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun labels(view: View): List<TextView> = when (view) {
            is TextView -> listOf(view)
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
            else -> emptyList()
        }
        val source = AccessibilityNodeInfo.obtain(TextView(context), 4).apply {
            packageName = "example.reader"
            isVisibleToUser = true
            setBoundsInScreen(Rect(50, 50, 200, 200))
            text = "Target line"
        }
        AccessibilityNodeInfo::class.java.getMethod("setSealed", Boolean::class.javaPrimitiveType).invoke(source, true)
        assertTrue(checkNotNull(source.captureAt(100, 100)).isCurrentSource(source))
        val window = AccessibilityWindowInfo.obtain()
        Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setBoundsInScreen(Rect(0, 0, 300, 500))
            setRoot(source)
        }
        val shadow = Shadow.extract<ShadowAccessibilityService>(service)
        shadow.setWindows(listOf(window))
        var submitted: String? = null
        val response = kotlinx.coroutines.CompletableDeferred<String>()
        service.executeTool = { _, text, action, language, _, _ ->
            assertEquals("Target line", text)
            assertEquals(com.example.data.model.BuiltinBotAction.TRANSLATE, action)
            submitted = language.code
            response.await()
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val drop = service.javaClass.getDeclaredMethod("inspectDrop", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            drop.invoke(service, 100, 100)
            val looper = Shadows.shadowOf(Looper.getMainLooper())
            assertEquals("LOADING_INLINE", field("state")?.toString())
            // Tap before advancing the clock: the shimmer must not block the tools.
            (field("inlineView") as View).performClick()
            labels(field("panel") as View).single { it.text.toString() in setOf("Copy original", "نسخ الأصل") }.performClick()
            val clipboard = service.getSystemService(android.content.ClipboardManager::class.java)
            val copied = checkNotNull(clipboard.primaryClip)
            assertEquals("Target line", copied.getItemAt(0).text.toString())
            assertTrue(copied.description.extras?.getBoolean(com.example.ime.SENSITIVE_CLIP_KEY) == true)
            assertNull(field("panel"))
            assertNull(submitted)

            drop.invoke(service, 100, 100)
            (field("bubble") as View).performClick()
            assertNotNull(field("panel"))
            labels(field("panel") as View).single { it.text.toString() in setOf("Translate", "ترجمة", "الترجمة") }.performClick()
            assertNull(submitted)
            labels(field("panel") as View).first { it.text.toString().contains("French") ||
                it.text.toString().contains("الفرنسية") }.performClick()
            val deadline = System.nanoTime() + 5_000_000_000
            while (submitted == null && System.nanoTime() < deadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals("fr", submitted)
            shadow.setWindows(emptyList())
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            response.complete("Réponse traduite")
            looper.idle()
            assertTrue(labels(field("inlineView") as View).any { it.text.toString() == "Réponse traduite" })
        } finally {
            controller.destroy()
        }
    }
}
