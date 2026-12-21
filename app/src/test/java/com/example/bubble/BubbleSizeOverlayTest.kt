package com.example.bubble

import android.content.Context
import android.content.res.Configuration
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
            val initialSize = params.width

            prefs.edit().putInt(BubblePreferences.SIZE, 95).commit()
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            service.onConfigurationChanged(Configuration(service.resources.configuration))

            assertTrue(params.width > initialSize)
            assertEquals(params.width, params.height)
            assertEquals(frame.right - params.width, params.x)
            assertSame(view, viewField.get(service))
            assertEquals(95, BubblePreferences.size(prefs))

            service.onUnbind(null)
            assertNull(viewField.get(service))
            assertNull(paramField.get(service))
            prefs.edit().putInt(BubblePreferences.SIZE, 100).commit()
            assertNull(viewField.get(service))
        } finally {
            controller.destroy()
        }
    }
}
