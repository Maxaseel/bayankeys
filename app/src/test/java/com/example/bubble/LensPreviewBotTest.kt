package com.example.bubble

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import androidx.test.core.app.ApplicationProvider
import com.example.BayanApplication
import com.example.data.model.BotIconOption
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LensPreviewBotTest {
    @Test fun selectedBotRunsOnCapturedTextAndDeletedBotIsNotShown() {
        val app = ApplicationProvider.getApplicationContext<BayanApplication>()
        val prefs = BubblePreferences.get(app)
        val repo = app.bayanRepository
        val id = runBlocking { repo.saveCustomBot(name = "Preview helper", prompt = "Help",
            iconOption = BotIconOption.BOT_CHAT, isPinnedToToolbar = false) }
        prefs.edit().clear().putBoolean(BubblePreferences.ENABLED, true)
            .putStringSet(BubblePreferences.PREVIEW_BOTS, setOf(id.toString())).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String): Any? = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun views(view: View): List<View> = listOf(view) + if (view is ViewGroup)
            (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()
        fun waitFor(predicate: () -> Boolean) {
            val end = System.nanoTime() + 8_000_000_000L
            while (!predicate() && System.nanoTime() < end) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(5)
            }
            assertTrue(predicate())
        }
        var received: Pair<String, Long>? = null
        service.executeTool = { _, text, _, _, bot, _ ->
            received = text to checkNotNull(bot).id
            "Bot reply"
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val source = BubbleCapture(1, app.packageName, "Captured text", null)
            val show = service.javaClass.getDeclaredMethod("showInline", BubbleCapture::class.java, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }
            assertEquals(true, show.invoke(service, source, false))
            fun card() = field("inlineView") as View
            fun botButton() = views(card()).firstOrNull {
                it.contentDescription?.toString() in setOf("Run bot: Preview helper", "تشغيل البوت: Preview helper")
            }
            waitFor { botButton() != null }
            assertTrue(views(card()).any { it is HorizontalScrollView })
            botButton()!!.performClick()
            waitFor { received != null }
            assertEquals("Captured text" to id, received)

            runBlocking { repo.deleteCustomBot(id) }
            assertEquals(true, show.invoke(service, source, false))
            waitFor { field("inlineBotWork")?.let { (it as kotlinx.coroutines.Job).isCompleted } == true }
            assertNull(botButton())
        } finally {
            controller.destroy()
            runBlocking { repo.deleteCustomBot(id) }
            prefs.edit().clear().commit()
        }
    }
}
