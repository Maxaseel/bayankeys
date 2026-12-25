package com.example.bubble

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Looper
import android.text.Spannable
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.test.core.app.ApplicationProvider
import com.example.BayanApplication
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35, 28])
class BubbleAppearanceTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun appChoiceAndBackgroundControlContrastEvenAgainstSystemChoice() {
        for (style in AppBackgroundStyle.entries) for (systemDark in listOf(false, true)) {
            val light = bubbleAppearance(ThemeMode.LIGHT, style, systemDark)
            val dark = bubbleAppearance(ThemeMode.DARK, style, systemDark)
            assertFalse(light.dark)
            assertTrue(dark.dark)
            assertTrue(ColorUtils.calculateContrast(light.text, light.card) >= 4.5)
            assertTrue(ColorUtils.calculateContrast(dark.text, dark.card) >= 4.5)
            assertEquals(systemDark, bubbleAppearance(ThemeMode.SYSTEM, style, systemDark).dark)
            assertEquals(systemDark, bubbleAppearance(ThemeMode.CUSTOM, style, systemDark).dark)
        }
    }

    @Test fun activePreviewToolsAndComparisonFollowSavedAppAppearanceWithoutLosingContent() {
        val settings = (context.applicationContext as BayanApplication).settingsRepository
        // The merged app manifest declares this signature permission. Robolectric's
        // pre-33 package shadow does not automatically grant it for this test APK.
        Shadows.shadowOf(context.applicationContext as Application)
            .grantPermissions("${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        val previousMode = runBlocking { settings.appThemeModeFlow.first() }
        val previousStyle = runBlocking { settings.appBackgroundStyleFlow.first() }
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        runBlocking { settings.setAppBackgroundStyle(AppBackgroundStyle.WARM); settings.setAppThemeMode(ThemeMode.DARK) }
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        fun field(name: String): Any? = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun all(view: View): List<View> = listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { all(view.getChildAt(it)) } else emptyList()
        fun bg(view: View): Int = (view.background as GradientDrawable).color!!.defaultColor
        fun await(message: String, condition: () -> Boolean) {
            val end = System.nanoTime() + 5_000_000_000L
            while (!condition() && System.nanoTime() < end) { looper.idle(); Thread.sleep(5) }
            looper.idle()
            assertTrue(message, condition())
        }
        val source = AccessibilityNodeInfo.obtain().apply {
            packageName = "example.source"
            text = "hello world"
            isVisibleToUser = true
            setBoundsInScreen(Rect(50, 80, 150, 120))
        }
        val capture = BubbleCapture(1, "example.source", "hello world", source)
        val dark = bubbleAppearance(ThemeMode.DARK, AppBackgroundStyle.WARM, false)
        val light = bubbleAppearance(ThemeMode.LIGHT, AppBackgroundStyle.WARM, true)
        var started = false
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            started = true
            service.javaClass.getDeclaredMethod("showInline", BubbleCapture::class.java, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }.invoke(service, capture, false)
            val card = field("inlineView") as View
            val sourceText = all(card).filterIsInstance<TextView>().first { it.text.toString() == "hello world" }
            await("initial dark preview") { bg(card) == dark.card && sourceText.currentTextColor == dark.text }
            android.text.Selection.setSelection(sourceText.text as Spannable, 0, 5)
            runBlocking { settings.setAppThemeMode(ThemeMode.LIGHT) }
            await("preview after selecting light") { bg(card) == light.card && sourceText.currentTextColor == light.text }
            assertSame(card, field("inlineView"))
            assertEquals(0, sourceText.selectionStart)
            assertEquals(5, sourceText.selectionEnd)
            runBlocking { settings.setAppThemeMode(ThemeMode.SYSTEM) }
            val config = Configuration(service.resources.configuration)
            val isSystemDark = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            await("system mode applied") {
                field("appearanceMode") == ThemeMode.SYSTEM &&
                    bg(card) == bubbleAppearance(ThemeMode.SYSTEM, AppBackgroundStyle.WARM, isSystemDark).card
            }
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (isSystemDark) Configuration.UI_MODE_NIGHT_NO else Configuration.UI_MODE_NIGHT_YES
            service.onConfigurationChanged(config)
            assertSame(card, field("inlineView"))
            assertEquals(bubbleAppearance(ThemeMode.SYSTEM, AppBackgroundStyle.WARM, !isSystemDark).card, bg(card))
            assertEquals(0, sourceText.selectionStart)
            assertEquals(5, sourceText.selectionEnd)
            runBlocking { settings.setAppThemeMode(ThemeMode.LIGHT) }
            await("light mode restored") { bg(card) == light.card }
            runBlocking { settings.setAppBackgroundStyle(AppBackgroundStyle.NEUTRAL) }
            val neutral = bubbleAppearance(ThemeMode.LIGHT, AppBackgroundStyle.NEUTRAL, false)
            await("preview follows background style") { bg(card) == neutral.card }
            runBlocking { settings.setAppBackgroundStyle(AppBackgroundStyle.WARM) }
            await("background style restored") { bg(card) == light.card }
            sourceText.performClick()
            val panel = field("panel") as View
            val title = all(panel).filterIsInstance<TextView>().first { it.text.toString() in setOf("Writing tools", "أدوات الكتابة") }
            val button = all(panel).filterIsInstance<Button>().first()
            assertEquals(light.background, bg(panel))
            assertEquals(light.text, title.currentTextColor)
            assertEquals(light.card, bg(button))
            runBlocking { settings.setAppThemeMode(ThemeMode.DARK) }
            await("open tools after selecting dark") { bg(panel) == dark.background && title.currentTextColor == dark.text && bg(button) == dark.card }
            assertSame(panel, field("panel"))
            service.javaClass.getDeclaredMethod("showToolResult", BubbleCapture::class.java, String::class.java,
                Function0::class.java, Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).apply { isAccessible = true }
                .invoke(service, capture, "hello friend", { Unit }, true, false)
            val result = field("inlineView") as View
            val resultText = all(result).filterIsInstance<TextView>().first { it.text.toString() == "hello friend" }
            assertEquals(dark.card, bg(result))
            fun highlight(): Int = (resultText.text as Spanned).getSpans(0, resultText.length(), ForegroundColorSpan::class.java).first().foregroundColor
            assertEquals(0xFF20B99B.toInt(), highlight())
            runBlocking { settings.setAppThemeMode(ThemeMode.LIGHT) }
            await("comparison follows light theme") { bg(result) == light.card && resultText.currentTextColor == light.text && highlight() == 0xFF006C50.toInt() }
            assertSame(result, field("inlineView"))
            assertEquals("hello friend", resultText.text.toString())
        } finally {
            if (started) controller.destroy()
            BubblePreferences.get(context).edit().clear().commit()
            runBlocking { settings.setAppThemeMode(previousMode); settings.setAppBackgroundStyle(previousStyle) }
        }
    }
}
