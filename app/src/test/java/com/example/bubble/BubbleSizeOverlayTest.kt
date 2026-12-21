package com.example.bubble

import android.content.Context
import android.content.res.Configuration
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleSizeOverlayTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() { BubblePreferences.get(context).edit().clear().commit() }
    @After fun cleanup() { BubblePreferences.get(context).edit().clear().commit() }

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
            assertTrue(tabWidth < initialHeight)
            assertEquals("", view.text.toString())

            prefs.edit().putInt(BubblePreferences.SIZE, 95).commit()
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            service.onConfigurationChanged(Configuration(service.resources.configuration))

            assertTrue(params.height > initialHeight)
            assertEquals(tabWidth, params.width)
            assertEquals(frame.right - params.width, params.x)
            assertSame(view, viewField.get(service))
            assertEquals(95, BubblePreferences.size(prefs))

            assertTrue(view.performClick())
            val panelField = service.javaClass.getDeclaredField("panel").apply { isAccessible = true }
            assertNotNull(panelField.get(service))
            view.performClick()
            assertNull(panelField.get(service))

            val y = params.y + params.height / 2f
            val start = params.x + params.width / 2f
            val end = frame.left + params.height / 2f
            fun touch(action: Int, x: Float) {
                val event = MotionEvent.obtain(0L, 20L, action, x, y, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            touch(MotionEvent.ACTION_DOWN, start)
            touch(MotionEvent.ACTION_MOVE, end)
            assertEquals(params.height, params.width)
            assertEquals("⌕", view.text.toString())
            assertTrue(params.height < 95 * service.resources.displayMetrics.density)
            assertTrue(params.y + params.height < y)
            touch(MotionEvent.ACTION_UP, end)
            assertEquals(tabWidth, params.width)
            assertEquals("", view.text.toString())
            assertEquals(frame.left, params.x)
            assertFalse(prefs.getBoolean(BubblePreferences.RIGHT, true))
            assertNotNull(panelField.get(service)) // Empty hit opens the tools with an explanation.
            assertSame(view, viewField.get(service))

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
        fun descendants(view: View): Sequence<View> = sequence {
            yield(view)
            if (view is ViewGroup) {
                for (i in 0 until view.childCount) yieldAll(descendants(view.getChildAt(i)))
            }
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
            val lens = descendants(panel).filterIsInstance<TextView>()
                .first { it.text.toString().startsWith("⌖") }
            assertTrue(lens.performClick())
            assertEquals("⌖", bubble.text.toString())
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

}
