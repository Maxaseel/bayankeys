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
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.Button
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleSizeOverlayTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun buttonsIn(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is android.view.ViewGroup -> (0 until view.childCount).flatMap { buttonsIn(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun viewsIn(view: View): List<View> = listOf(view) + when (view) {
        is android.view.ViewGroup -> (0 until view.childCount).flatMap { viewsIn(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun chooseMode(service: AiBubbleService, ar: String, en: String) {
        val orbit = service.javaClass.getDeclaredField("orbit").apply { isAccessible = true }.get(service) as View
        val main = Shadows.shadowOf(Looper.getMainLooper())
        main.idleFor(Duration.ofMillis(500))
        viewsIn(orbit).single { it.contentDescription?.toString() in setOf(ar, en) }.performClick()
        main.idleFor(Duration.ofMillis(350))
    }

    @Before fun reset() { BubblePreferences.get(context).edit().clear().commit() }
    @After fun cleanup() { BubblePreferences.get(context).edit().clear().commit() }

    @Config(qualifiers = "ar-ldrtl")
    @Test fun debugConnectionAndEventLogContainsMetadataWithoutEventText() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        org.robolectric.shadows.ShadowLog.clear()
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED).apply {
                packageName = context.packageName
                text.add("synthetic private contents")
            }
            service.onAccessibilityEvent(event)
            val logs = org.robolectric.shadows.ShadowLog.getLogsForTag("BayanA11y").map { it.msg.orEmpty() }
            if (com.example.BuildConfig.DEBUG) {
                assertTrue(logs.any { it.contains("connected windows=") && it.contains("serviceInfo=") })
                assertTrue(logs.any { it.contains("event type=${AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED}") &&
                    it.contains("pkg=${context.packageName}") && it.contains("root=") })
            } else {
                assertTrue(logs.isEmpty())
            }
            assertTrue(logs.none { it.contains("synthetic private contents") })
        } finally {
            controller.destroy()
        }
    }

    @Test fun serviceIsBoundByAndroidAndRequestsWindowContentEvents() {
        val info = context.packageManager.getServiceInfo(
            android.content.ComponentName(context, AiBubbleService::class.java), 0
        )
        assertEquals(android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE, info.permission)
        val xml = context.resources.getXml(com.example.R.xml.ai_bubble_service)
        try {
            while (xml.next() != org.xmlpull.v1.XmlPullParser.START_TAG) Unit
            val ns = "http://schemas.android.com/apk/res/android"
            val events = xml.getAttributeIntValue(ns, "accessibilityEventTypes", 0)
            val flags = xml.getAttributeIntValue(ns, "accessibilityFlags", 0)
            assertNull(xml.getAttributeValue(ns, "packageNames"))
            assertTrue(xml.getAttributeBooleanValue(ns, "canRetrieveWindowContent", false))
            assertTrue(xml.getAttributeBooleanValue(ns, "canTakeScreenshot", false))
            for (event in listOf(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, AccessibilityEvent.TYPE_VIEW_FOCUSED)) {
                assertTrue(events and event != 0)
            }
            assertTrue(flags and android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS != 0)
        } finally {
            xml.close()
        }
    }

    @Test fun lensChatOverlayReleasesFocusOnDownAndRestoresDraftAfterReturningToTools() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        val workspace = (service.application as com.example.BayanApplication).chatWorkspace
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun openChat(text: String?) = service.javaClass.getDeclaredMethod("showLensChat", String::class.java)
            .apply { isAccessible = true }.invoke(service, text)
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val active = workspace.state.value.activeId
            openChat("Captured draft")
            val lensId = checkNotNull(workspace.lensWindowId)
            val card = field("chatCard") as android.widget.LinearLayout
            val params = card.layoutParams as WindowManager.LayoutParams
            assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, params.type)
            assertTrue(params.flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM != 0)
            val edit = viewsIn(card).filterIsInstance<android.widget.EditText>().single()
            assertEquals("Captured draft", edit.text.toString())
            val now = android.os.SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 1f, 1f, 0)
            try {
                edit.dispatchTouchEvent(down)
                assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                (field("bubble") as View).dispatchTouchEvent(down)
                assertTrue(params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            } finally {
                down.recycle()
            }
            edit.setText("Updated draft")
            val back = viewsIn(card).filterIsInstance<android.widget.ImageButton>()
                .single { it.contentDescription?.toString() in setOf("العودة إلى الأدوات", "Back to tools") }
            assertNotNull(back.drawable)
            back.performClick()
            assertNull(field("chatCard"))
            val tools = buttonsIn(field("panel") as View).filterNot { it.text.toString() == "×" }
            assertTrue(tools.isNotEmpty())
            tools.forEach { assertTrue(it.text.toString(), it.compoundDrawablesRelative.any { icon -> icon != null }) }
            tools.single { it.text.toString() in setOf("دردشة العدسة", "Lens chat") }.performClick()
            assertEquals(lensId, workspace.lensWindowId)
            assertEquals(active, workspace.state.value.activeId)
            val reopened = field("chatCard") as android.widget.LinearLayout
            val restored = viewsIn(reopened)
                .filterIsInstance<android.widget.EditText>().single()
            assertEquals("Updated draft", restored.text.toString())
            buttonsIn(reopened).single { it.text.toString() in setOf("فتح في التطبيق", "Open in app") }.performClick()
            assertNull(field("chatCard"))
            assertNull(workspace.lensWindowId)
            assertEquals(lensId, workspace.state.value.activeId)
            assertEquals("Updated draft", workspace.state.value.active.draft)
            assertTrue(workspace.state.value.active.open)
            assertEquals(com.example.MainActivity::class.java.name,
                Shadows.shadowOf(service.application).nextStartedActivity.component?.className)
            workspace.close(lensId)
        } finally {
            controller.destroy()
            workspace.lensWindowId?.let(workspace::endLensWindow)
        }
    }

    @Test fun attachmentPickerReturnsToTheSameChatAfterAnInterrupt() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        val workspace = (service.application as com.example.BayanApplication).chatWorkspace
        val main = Shadows.shadowOf(Looper.getMainLooper())
        fun card() = service.javaClass.getDeclaredField("chatCard").apply { isAccessible = true }.get(service) as View?
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            service.javaClass.getDeclaredMethod("showLensChat", String::class.java)
                .apply { isAccessible = true }.invoke(service, "Existing draft")
            val id = checkNotNull(workspace.lensWindowId)
            fun launchPicker(): android.content.Intent {
                viewsIn(checkNotNull(card())).filterIsInstance<android.widget.ImageButton>()
                    .single { it.contentDescription?.toString() in setOf("إرفاق ملف", "Attach file") }.performClick()
                return checkNotNull(Shadows.shadowOf(service.application).nextStartedActivity)
            }
            for (result in listOf(android.app.Activity.RESULT_CANCELED, android.app.Activity.RESULT_OK)) {
                val launch = launchPicker()
                assertNull(card())
                service.onInterrupt()
                val uri = android.net.Uri.parse("content://fixture/sample.bin")
                val host = Robolectric.buildActivity(LensInputActivity::class.java, launch).create()
                try {
                    val activity = host.get()
                    val picker = Shadows.shadowOf(activity).nextStartedActivityForResult
                    assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT, picker.intent.action)
                    Shadows.shadowOf(activity).receiveResult(picker.intent, result,
                        if (result == android.app.Activity.RESULT_OK) android.content.Intent().setData(uri) else null)
                    main.idle()
                    assertEquals(id, workspace.lensWindowId)
                    val restored = viewsIn(checkNotNull(card())).filterIsInstance<android.widget.EditText>().single()
                    assertEquals("Existing draft", restored.text.toString())
                    if (result == android.app.Activity.RESULT_OK) {
                        val deadline = System.nanoTime() + 5_000_000_000
                        while (workspace.state.value.windows.getValue(id).draftAttachments.isEmpty() &&
                            System.nanoTime() < deadline) {
                            main.idle()
                            Thread.sleep(5)
                        }
                        assertEquals(uri, workspace.state.value.windows.getValue(id).draftAttachments.single().uri)
                    }
                } finally { host.destroy() }
            }
        } finally {
            controller.destroy()
            workspace.lensWindowId?.let(workspace::endLensWindow)
        }
    }

    @Test fun minimizeAndCloseIconsKeepTheLensDraft() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        val workspace = (service.application as com.example.BayanApplication).chatWorkspace
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun open() = service.javaClass.getDeclaredMethod("showLensChat", String::class.java)
            .apply { isAccessible = true }.invoke(service, null)
        fun icon(card: View, ar: String, en: String) = viewsIn(card).filterIsInstance<android.widget.ImageButton>()
            .single { it.contentDescription?.toString() in setOf(ar, en) }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            open()
            val id = checkNotNull(workspace.lensWindowId)
            val card = field("chatCard") as View
            viewsIn(card).filterIsInstance<android.widget.EditText>().single().setText("Draft")
            val minimize = icon(card, "تصغير", "Minimize")
            assertNotNull(minimize.drawable)
            assertEquals(0xFF53D8AA.toInt(), minimize.imageTintList?.defaultColor)
            minimize.performClick()
            assertNull(field("chatCard"))
            assertEquals("Draft", workspace.state.value.windows.getValue(id).draft)
            open()
            val reopened = field("chatCard") as View
            val close = icon(reopened, "إغلاق", "Close")
            assertNotNull(close.drawable)
            assertEquals(0xFFE5484D.toInt(), close.imageTintList?.defaultColor)
            close.performClick()
            assertNull(field("chatCard"))
            assertEquals(id, workspace.lensWindowId)
            assertEquals("Draft", workspace.state.value.windows.getValue(id).draft)
        } finally {
            controller.destroy()
            workspace.lensWindowId?.let(workspace::endLensWindow)
        }
    }

    @Test fun floatingChatKeepsMessageViewsAndDraftWhileSwitchingTools() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        val workspace = (service.application as com.example.BayanApplication).chatWorkspace
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun open() = service.javaClass.getDeclaredMethod("showLensChat", String::class.java)
            .apply { isAccessible = true }.invoke(service, null)
        @Suppress("UNCHECKED_CAST")
        val states = workspace.javaClass.getDeclaredField("mutableState").apply { isAccessible = true }
            .get(workspace) as kotlinx.coroutines.flow.MutableStateFlow<com.example.ui.ChatWorkspaceState>
        val main = Shadows.shadowOf(Looper.getMainLooper())
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            open()
            val id = checkNotNull(workspace.lensWindowId)
            val card = field("chatCard") as View
            val composer = viewsIn(card).single { it.tag == "lens_chat_composer" }
            val entry = viewsIn(composer).filterIsInstance<android.widget.EditText>().single()
            val send = viewsIn(composer).filterIsInstance<android.widget.ImageButton>()
                .single { it.contentDescription.toString() in setOf("إرسال", "Send") }
            val stop = viewsIn(composer).filterIsInstance<android.widget.ImageButton>()
                .single { it.contentDescription.toString() in setOf("إيقاف الرد", "Stop reply") }
            assertFalse(send.isEnabled)
            assertEquals(View.GONE, stop.visibility)
            entry.setText("Draft")
            main.idle()
            assertTrue(send.isEnabled)
            val messages = listOf(
                com.example.ui.ChatMessage(1, "Question", isUser = true),
                com.example.ui.ChatMessage(2, "Partial", isUser = false)
            )
            fun update(reply: String) {
                val current = states.value
                val window = current.windows.getValue(id)
                states.value = current.copy(windows = current.windows + (id to window.copy(
                    messages = messages.dropLast(1) + messages.last().copy(text = reply), busy = true)))
                main.idle()
            }
            update("Partial")
            val conversation = viewsIn(card).single { it.tag == "lens_chat_messages" } as android.view.ViewGroup
            assertEquals(2, conversation.childCount)
            val user = conversation.getChildAt(0) as TextView
            val answer = conversation.getChildAt(1) as TextView
            assertEquals("Question", user.text.toString())
            assertNotNull(user.background)
            assertEquals("Partial", answer.text.toString())
            assertNull(answer.background)
            assertEquals(View.GONE, send.visibility)
            assertEquals(View.VISIBLE, stop.visibility)
            assertEquals(0xFFE5484D.toInt(), stop.imageTintList?.defaultColor)
            update("Partial answer")
            assertSame(answer, conversation.getChildAt(1))
            assertEquals("Partial answer", answer.text.toString())
            viewsIn(card).filterIsInstance<android.widget.ImageButton>()
                .single { it.contentDescription?.toString() in setOf("العودة إلى الأدوات", "Back to tools") }.performClick()
            assertNull(field("chatCard"))
            assertTrue(workspace.state.value.windows.getValue(id).busy)
            open()
            val reopened = field("chatCard") as View
            assertEquals("Draft", viewsIn(reopened).filterIsInstance<android.widget.EditText>().single().text.toString())
            assertTrue(viewsIn(reopened).filterIsInstance<TextView>().any { it.text.toString() == "Partial answer" })
            val current = states.value
            val window = current.windows.getValue(id)
            states.value = current.copy(windows = current.windows + (id to window.copy(
                busy = false, messages = window.messages.dropLast(1) + window.messages.last().copy(responseIncomplete = true))))
            main.idle()
            val reopenedIcons = viewsIn(reopened).filterIsInstance<android.widget.ImageButton>()
            assertEquals(View.VISIBLE, reopenedIcons.single { it.contentDescription.toString() in setOf("إرسال", "Send") }.visibility)
            assertEquals(View.GONE, reopenedIcons.single { it.contentDescription.toString() in setOf("إيقاف الرد", "Stop reply") }.visibility)
            assertTrue(buttonsIn(reopened).any { it.text.toString() in setOf("متابعة الرد", "Continue reply") && it.visibility == View.VISIBLE })
        } finally {
            controller.destroy()
            workspace.lensWindowId?.let(workspace::endLensWindow)
        }
    }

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
            val expectedWidth = (36 * service.resources.displayMetrics.density).roundToInt()
            assertEquals(expectedWidth, params.width)
            assertTrue(params.width < initialHeight)
            assertEquals("", view.text.toString())

            prefs.edit().putInt(BubblePreferences.SIZE, 95).commit()
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            service.onConfigurationChanged(Configuration(service.resources.configuration))

            assertTrue(params.height > initialHeight)
            assertEquals(expectedWidth, params.width)
            prefs.edit().putBoolean(BubblePreferences.RIGHT, false).putInt(BubblePreferences.SIZE, 120).commit()
            assertEquals(frame.left, params.x)
            assertEquals(expectedWidth, params.width)
            prefs.edit().putBoolean(BubblePreferences.RIGHT, true).putInt(BubblePreferences.SIZE, 95).commit()
            val tabWidth = params.width
            assertEquals(frame.right - params.width, params.x)
            assertSame(view, viewField.get(service))
            assertEquals(95, BubblePreferences.size(prefs))

            // Let the asynchronous language preference apply before comparing drawables.
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val background = view.background
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertSame(background, view.background)
            prefs.edit().putStringSet(BubblePreferences.TOOLS, setOf("translate")).commit()
            assertSame(background, view.background)

            assertTrue(view.performClick())
            val panelField = service.javaClass.getDeclaredField("orbit").apply { isAccessible = true }
            assertNotNull(panelField.get(service))
            view.performClick()
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            assertNull(panelField.get(service))

            fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }
            val tabBounds = listOf(params.x, params.y, params.width, params.height)
            val y = params.y + params.height / 2f
            val start = params.x + params.width / 2f
            val end = frame.centerX().toFloat() + 25
            fun touch(action: Int, x: Float, rawY: Float = y) {
                val event = MotionEvent.obtain(0L, 20L, action, x, rawY, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            touch(MotionEvent.ACTION_DOWN, start)
            assertTrue(view.isPressed)
            assertNull(panelField.get(service))
            touch(MotionEvent.ACTION_UP, start)
            assertNotNull(panelField.get(service))
            assertFalse(view.isPressed)
            assertEquals("DOCKED", field("state").get(service).toString())
            view.performClick()
            touch(MotionEvent.ACTION_DOWN, start - tabWidth / 2f + 1f)
            touch(MotionEvent.ACTION_MOVE, start - tabWidth / 2f + 1.5f)
            assertNull(panelField.get(service))
            assertEquals("DOCKED", field("state").get(service).toString())
            val slop = maxOf(ViewConfiguration.get(service).scaledTouchSlop, (12 * service.resources.displayMetrics.density).roundToInt())
            touch(MotionEvent.ACTION_MOVE, start - tabWidth / 2f - slop - 1f)
            assertEquals("DRAG_LENS", field("state").get(service).toString())
            assertTrue(kotlin.math.abs(field("dragY").getInt(service) - y) <= 2f)
            val lens = field("dragLens").get(service) as View
            val lensParams = lens.layoutParams as WindowManager.LayoutParams
            val lensBounds = listOf(lensParams.x, lensParams.y, lensParams.width, lensParams.height)
            assertEquals(listOf(frame.left, frame.top, frame.width(), frame.height()), lensBounds)
            assertTrue(lensParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE != 0)
            assertEquals(0f, params.alpha, 0f)
            assertNotSame(view, lens)
            val lensSize = field("dragLensSize").getInt(service)
            assertEquals((40 * service.resources.displayMetrics.density).roundToInt(), lensSize)
            assertEquals("عدسة النص", view.contentDescription.toString())
            assertSame(view, viewField.get(service))
            assertEquals(tabBounds, listOf(params.x, params.y, params.width, params.height))
            // Several large moves without advancing the looper. Each position must
            // track the newest input directly, even when window changes are reported.
            for (rawX in listOf(frame.left + lensSize.toFloat(), end - 12f, end)) {
                touch(MotionEvent.ACTION_MOVE, rawX)
                assertEquals(tabBounds, listOf(params.x, params.y, params.width, params.height))
                assertEquals(rawX.toInt(), field("dragX").getInt(service))
                service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
                assertEquals(rawX.toInt(), field("dragX").getInt(service))
            }
            assertSame(view, viewField.get(service))
            assertEquals("", view.text.toString())
            assertEquals("عدسة النص", view.contentDescription.toString())
            assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_SECURE)
            val dragAlpha = view.alpha
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(121))
            touch(MotionEvent.ACTION_MOVE, end)
            assertEquals(dragAlpha, view.alpha, 0.001f)
            val targetX = field("dragX").getInt(service)
            val targetY = field("dragY").getInt(service)
            assertTrue(targetY + lensSize / 2 < y)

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
            val preview = lens.javaClass.getDeclaredMethod("getPreviewText").apply { isAccessible = true }
            val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            mainLooper.idleFor(Duration.ofMillis(199))
            assertNull(preview.invoke(lens))
            mainLooper.idleFor(Duration.ofMillis(1))
            assertEquals("Target line", preview.invoke(lens))
            assertNull(field("inlineView").get(service))
            assertNull(field("captureFlash").get(service))

            node.isPassword = true
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            mainLooper.idleFor(Duration.ofMillis(200))
            assertNull(preview.invoke(lens))
            node.isPassword = false
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            mainLooper.idleFor(Duration.ofMillis(200))
            assertEquals("Target line", preview.invoke(lens))

            // A release sample at the top of the screen must not move the visible lens.
            touch(MotionEvent.ACTION_UP, end, frame.top.toFloat())
            assertNull(preview.invoke(lens))
            assertEquals("", view.text.toString())
            assertEquals(tabBounds, listOf(params.x, params.y, params.width, params.height))
            assertTrue(params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE != 0)
            val expectedY = (targetY - tabBounds[3] / 2).coerceIn(frame.top, frame.bottom - tabBounds[3])
            assertEquals("RESULT_INLINE", field("state").get(service).toString())
            val inline = field("inlineView").get(service) as android.view.ViewGroup
            val sourceText = inline.getChildAt(0) as TextView
            assertEquals(View.LAYOUT_DIRECTION_RTL, inline.layoutDirection)
            val actions = inline.getChildAt(1) as android.widget.HorizontalScrollView
            val actionRow = actions.getChildAt(0) as android.view.ViewGroup
            assertNotNull((0 until actionRow.childCount).map(actionRow::getChildAt)
                .filterIsInstance<android.widget.ImageButton>()
                .singleOrNull { it.contentDescription == "نسخ النص الأصلي" })
            val inlineParams = inline.layoutParams as WindowManager.LayoutParams
            assertEquals(target.left.coerceIn(frame.left, frame.right - inlineParams.width), inlineParams.x)
            assertEquals(target.top, inlineParams.y)
            assertEquals("Target line", sourceText.text.toString())
            val flash = field("captureFlash").get(service) as View
            val flashParams = flash.layoutParams as WindowManager.LayoutParams
            assertEquals(targetX, flashParams.x + flashParams.width / 2)
            assertEquals(targetY, flashParams.y + flashParams.height / 2)
            assertTrue(flashParams.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE != 0)
            val scale = lens.javaClass.getDeclaredMethod("getSettleScale").apply { isAccessible = true }
            val docking = field("dockAnimation").get(service) as android.animation.ValueAnimator
            val lensY = lens.javaClass.getDeclaredField("lensY").apply { isAccessible = true }
            assertEquals(targetY, lensParams.y + lensY.getInt(lens))
            assertEquals(220L, docking.duration)
            docking.currentPlayTime = 70
            assertTrue(kotlin.math.abs(targetY - (lensParams.y + lensY.getInt(lens))) <= 1)
            assertTrue((scale.invoke(lens) as Float) < 1f)
            assertEquals(tabBounds, listOf(params.x, params.y, params.width, params.height))
            docking.end()
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
            assertSame(flash, field("captureFlash").get(service))
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            assertNull(field("captureFlash").get(service))
            assertNull(field("dragLens").get(service))
            assertEquals(1f, params.alpha, 0f)
            assertEquals("RESULT_INLINE", field("state").get(service).toString())
            assertEquals("Target line", sourceText.text.toString())
            inline.measure(View.MeasureSpec.makeMeasureSpec(inlineParams.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(inlineParams.height, View.MeasureSpec.EXACTLY))
            inline.layout(0, 0, inlineParams.width, inlineParams.height)
            assertEquals(inline.width, sourceText.width)
            assertTrue(sourceText.bottom <= actions.top)
            assertTrue(actions.bottom <= inline.height)
            assertEquals(frame.right - tabWidth, params.x)
            assertEquals(expectedY, params.y)
            assertEquals(tabWidth, params.width)
            assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
            assertNotEquals("عدسة النص", view.contentDescription.toString())
            assertTrue(prefs.getBoolean(BubblePreferences.RIGHT, false))
            assertNull(panelField.get(service))
            val outside = MotionEvent.obtain(0L, 20L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            try { inline.dispatchTouchEvent(outside) } finally { outside.recycle() }
            assertEquals("DOCKED", field("state").get(service).toString())
            assertNull(field("inlineView").get(service))
            assertSame(view, viewField.get(service))

            node.setBoundsInScreen(frame)
            touch(MotionEvent.ACTION_DOWN, params.x + tabWidth / 2f)
            touch(MotionEvent.ACTION_MOVE, frame.left + 30f)
            mainLooper.idleFor(Duration.ofMillis(500))
            touch(MotionEvent.ACTION_MOVE, frame.left + 50f)
            touch(MotionEvent.ACTION_UP, frame.left + 50f)
            assertNull(field("inlineView").get(service))
            assertNull(field("captureFlash").get(service))
            assertEquals(140L, (field("dockAnimation").get(service) as android.animation.ValueAnimator).duration)
            (field("dockAnimation").get(service) as android.animation.ValueAnimator).end()
            node.setBoundsInScreen(target)

            val beforeCancel = listOf(params.x, params.y, params.width, params.height)
            touch(MotionEvent.ACTION_DOWN, params.x + tabWidth / 2f)
            touch(MotionEvent.ACTION_MOVE, frame.left + 30f)
            val cancelY = (field("dragY").getInt(service) - tabBounds[3] / 2)
                .coerceIn(frame.top, frame.bottom - tabBounds[3])
            touch(MotionEvent.ACTION_CANCEL, 0f)
            assertEquals(beforeCancel, listOf(params.x, params.y, params.width, params.height))
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(160))
            assertEquals(frame.left, params.x)
            assertEquals(cancelY, params.y)
            assertEquals(tabWidth, params.width)
            assertNull(field("inlineView").get(service))

            // If the usable screen changes during a drag, a late UP must not
            // read from the old target or be interpreted as a click.
            touch(MotionEvent.ACTION_DOWN, params.x + tabWidth / 2f)
            touch(MotionEvent.ACTION_MOVE, end)
            assertEquals("DRAG_LENS", field("state").get(service).toString())
            val keyboard = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(keyboard).apply {
                setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
                setBoundsInScreen(Rect(frame.left, frame.centerY(), frame.right, frame.bottom))
            }
            Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window, keyboard))
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertEquals("DOCKED", field("state").get(service).toString())
            assertEquals(tabWidth, params.width)
            assertTrue(params.y + params.height <= frame.centerY())
            assertFalse(view.isPressed)
            touch(MotionEvent.ACTION_UP, end)
            assertNull(field("inlineView").get(service))
            assertNull(panelField.get(service))
            touch(MotionEvent.ACTION_DOWN, params.x + tabWidth / 2f)
            touch(MotionEvent.ACTION_UP, params.x + tabWidth / 2f)
            assertNotNull(panelField.get(service))

            service.onUnbind(null)
            assertNull(viewField.get(service))
            assertNull(paramField.get(service))
            prefs.edit().putInt(BubblePreferences.SIZE, 100).commit()
            assertNull(viewField.get(service))
        } finally {
            controller.destroy()
        }
    }
    @Test fun keyboardFrameChangeDuringDockDoesNotRescaleReleaseHeight() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val frame = service.javaClass.getDeclaredMethod("screen").apply { isAccessible = true }
                .invoke(service) as Rect
            val params = field("bubbleParams").get(service) as WindowManager.LayoutParams
            val view = field("bubble").get(service) as View
            val keyboardTop = frame.top + frame.height() * 3 / 4
            val keyboard = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(keyboard).apply {
                setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
                setBoundsInScreen(Rect(frame.left, keyboardTop, frame.right, frame.bottom))
            }
            val shadow = Shadow.extract<ShadowAccessibilityService>(service)
            fun touch(action: Int, x: Float, y: Float) {
                val event = MotionEvent.obtain(0L, 20L, action, x, y, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            val tabHeight = params.height
            for ((index, y) in listOf(frame.top + 4, frame.centerY(), keyboardTop - 4, frame.bottom - 4).withIndex()) {
                val releaseX = frame.centerX().toFloat() + if (index % 2 == 0) -30 else 30
                val source = AccessibilityNodeInfo().apply {
                    packageName = "example.reader" + (index % 2)
                    isVisibleToUser = true
                    setBoundsInScreen(frame)
                    text = "There are currently no recordings"
                }
                val appWindow = AccessibilityWindowInfo.obtain()
                Shadow.extract<ShadowAccessibilityWindowInfo>(appWindow).apply {
                    setType(AccessibilityWindowInfo.TYPE_APPLICATION)
                    setBoundsInScreen(frame)
                    setRoot(source)
                }
                shadow.setWindows(listOf(appWindow))
                touch(MotionEvent.ACTION_DOWN, params.x + params.width / 2f, params.y + tabHeight / 2f)
                touch(MotionEvent.ACTION_MOVE, releaseX, y.toFloat())
                val beforeRelease = field("dragY").getInt(service)
                val lens = field("dragLens").get(service) as View
                val lensY = lens.javaClass.getDeclaredField("lensY").apply { isAccessible = true }
                val canvasY = (lens.layoutParams as WindowManager.LayoutParams).y
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
                touch(MotionEvent.ACTION_UP, releaseX, frame.top.toFloat())
                val animator = field("dockAnimation").get(service) as android.animation.ValueAnimator
                assertEquals(beforeRelease, canvasY + lensY.getInt(lens))
                animator.currentPlayTime = 70
                val yDuringAnimation = canvasY + lensY.getInt(lens)
                assertTrue(kotlin.math.abs(yDuringAnimation - beforeRelease) <= tabHeight / 2)
                shadow.setWindows(listOf(appWindow, keyboard))
                service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val expectedY = (beforeRelease - tabHeight / 2).coerceIn(frame.top, keyboardTop - tabHeight)
                animator.end()
                assertEquals("Y at the end of docking for release at $beforeRelease", expectedY, params.y)
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                assertEquals("Y after geometry refresh for release at $beforeRelease", expectedY, params.y)
                val inline = field("inlineView").get(service) as View
                touch(MotionEvent.ACTION_DOWN, params.x + params.width / 2f, params.y + tabHeight / 2f)
                val outside = MotionEvent.obtain(0L, 20L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
                try { inline.dispatchTouchEvent(outside) } finally { outside.recycle() }
                touch(MotionEvent.ACTION_CANCEL, releaseX, y.toFloat())
                assertNull(field("inlineView").get(service))
                assertEquals(expectedY, params.y)
                shadow.setWindows(listOf(appWindow))
                service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                assertEquals((beforeRelease - tabHeight / 2).coerceIn(frame.top, frame.bottom - tabHeight), params.y)
            }
        } finally {
            controller.destroy()
        }
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun dragLensDrawsGlassAndHandleWithoutSquareBackground() {
        val type = Class.forName("com.example.bubble.AiBubbleService\$DragLensView")
        val constructor = type.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }
        val lens = constructor.newInstance(context) as View
        type.getDeclaredMethod("setLensColor", Int::class.javaPrimitiveType)
            .apply { isAccessible = true }.invoke(lens, android.graphics.Color.BLUE)
        val spec = View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY)
        lens.measure(spec, spec)
        lens.layout(0, 0, 100, 100)
        type.getDeclaredMethod("placeLens", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType).apply { isAccessible = true }.invoke(lens, 30, 60, 50)
        val bitmap = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            lens.draw(android.graphics.Canvas(bitmap))
            assertEquals(0, android.graphics.Color.alpha(bitmap.getPixel(0, 0)))
            assertTrue(android.graphics.Color.alpha(bitmap.getPixel(30, 60)) > 0)
            val handle = bitmap.getPixel(47, 77)
            assertTrue(android.graphics.Color.alpha(handle) > 0)
            assertTrue(android.graphics.Color.blue(handle) > android.graphics.Color.red(handle))
            assertEquals(0, android.graphics.Color.alpha(bitmap.getPixel(4, 60)))
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun captureFlashDrawsHighContrastRingOnTransparentBackground() {
        val type = Class.forName("com.example.bubble.AiBubbleService\$CaptureFlashView")
        val view = type.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }
            .newInstance(context) as View
        view.layout(0, 0, 100, 100)
        val bitmap = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            view.draw(android.graphics.Canvas(bitmap))
            assertEquals(0, android.graphics.Color.alpha(bitmap.getPixel(50, 50)))
            val ring = bitmap.getPixel(7, 50)
            assertTrue(android.graphics.Color.alpha(ring) > 200)
            assertTrue(android.graphics.Color.green(ring) > android.graphics.Color.red(ring))
            assertEquals(android.graphics.Color.WHITE, bitmap.getPixel(2, 50))
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun searchIndicatorDrawsBrightArcWithoutObscuringCenter() {
        val type = Class.forName("com.example.bubble.AiBubbleService\$CaptureFlashView")
        val view = type.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }
            .newInstance(context) as View
        type.getMethod("setSearching", Boolean::class.javaPrimitiveType).invoke(view, true)
        type.getMethod("setAnimateSearch", Boolean::class.javaPrimitiveType).invoke(view, false)
        view.layout(0, 0, 100, 100)
        val bitmap = android.graphics.Bitmap.createBitmap(100, 100, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            view.draw(android.graphics.Canvas(bitmap))
            assertEquals(0, android.graphics.Color.alpha(bitmap.getPixel(50, 50)))
            assertEquals(android.graphics.Color.WHITE, bitmap.getPixel(50, 7))
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun copiedBubbleTextUsesClipboardHistoryAndPrivacySettings() = kotlinx.coroutines.runBlocking {
        val app = context as com.example.BayanApplication
        val settings = app.settingsRepository
        val dao = app.database.bayanDao()
        val oldSize = settings.sizeConfigFlow.first()
        val oldPrivacy = settings.clipboardPrivacyFlow.first()
        val text = "Bubble history test unique 378492"
        val excludedText = "Bubble excluded test unique 378492"
        val privateText = "Bubble incognito test unique 378492"
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        suspend fun remove(value: String) {
            dao.findClipboardByText(value)?.let { dao.deleteClipboardItem(it.id) }
        }
        try {
            listOf(text, excludedText, privateText).forEach { remove(it) }
            settings.updateSizeConfig { it.copy(incognitoMode = false) }
            settings.setClipboardPrivacy(0, "")
            val copy = service.javaClass.getDeclaredMethod(
                "copy", String::class.java, String::class.java, Boolean::class.javaPrimitiveType
            ).apply { isAccessible = true }
            assertEquals(true, copy.invoke(service, text, "example.reader", true))
            val clip = checkNotNull(service.getSystemService(android.content.ClipboardManager::class.java).primaryClip)
            assertEquals(text, clip.getItemAt(0).text.toString())
            assertFalse(clip.description.extras?.getBoolean(com.example.ime.SENSITIVE_CLIP_KEY) == true)
            kotlinx.coroutines.withTimeout(5000) {
                while (dao.findClipboardByText(text) == null) kotlinx.coroutines.delay(20)
            }
            kotlinx.coroutines.coroutineScope {
                repeat(5) { launch { service.saveCopiedText(text, "example.reader").join() } }
            }
            assertEquals(1, dao.getClipboardItemsOnce(1000).count { it.text == text })

            settings.setClipboardPrivacy(0, "example.excluded")
            service.saveCopiedText(excludedText, "example.excluded").join()
            assertNull(dao.findClipboardByText(excludedText))
            settings.updateSizeConfig { it.copy(incognitoMode = true) }
            service.saveCopiedText(privateText, "example.reader").join()
            assertNull(dao.findClipboardByText(privateText))
        } finally {
            listOf(text, excludedText, privateText).forEach { remove(it) }
            settings.updateSizeConfig { it.copy(incognitoMode = oldSize.incognitoMode) }
            settings.setClipboardPrivacy(oldPrivacy.retentionMinutes, oldPrivacy.excludedEditors.joinToString(","))
            controller.destroy()
        }
    }

    @Test fun reconnectAfterServiceRecreationRestoresEnabledBubble() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        fun start(): org.robolectric.android.controller.ServiceController<AiBubbleService> {
            val controller = Robolectric.buildService(AiBubbleService::class.java).create()
            AiBubbleService::class.java.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }
                .invoke(controller.get())
            return controller
        }
        fun bubble(service: AiBubbleService): Any? = AiBubbleService::class.java.getDeclaredField("bubble")
            .apply { isAccessible = true }.get(service)
        val first = start()
        assertNotNull(bubble(first.get()))
        first.destroy()
        val second = start()
        try {
            assertNotNull(bubble(second.get()))
        } finally {
            second.destroy()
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
            val panel = window("orbit")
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
            assertAllowsScreenshots(window("orbit"))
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

    @Test fun applyClosesToolsOnlyAfterSuccessfulReplacement() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun labels(view: View): List<TextView> = when (view) {
            is TextView -> listOf(view)
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
            else -> emptyList()
        }
        fun views(view: View): List<View> = listOf(view) + when (view) {
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { views(view.getChildAt(it)) }
            else -> emptyList()
        }
        val root = AccessibilityNodeInfo().apply { packageName = "example.editor" }
        val editor = AccessibilityNodeInfo.obtain(android.widget.EditText(context), 7).apply {
            packageName = "example.editor"
            text = "hello world"
            isVisibleToUser = true
            isEditable = true
            isEnabled = true
            isFocused = true
            setBoundsInScreen(Rect(50, 50, 200, 200))
            setTextSelection(6, 11)
            addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT)
        }
        Shadow.extract<org.robolectric.shadows.ShadowAccessibilityNodeInfo>(root).addChild(editor)
        AccessibilityNodeInfo::class.java.getMethod("setSealed", Boolean::class.javaPrimitiveType).invoke(root, true)
        val window = AccessibilityWindowInfo.obtain()
        Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setFocused(true)
            setRoot(root)
        }
        Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window))
        val editorShadow = Shadow.extract<org.robolectric.shadows.ShadowAccessibilityNodeInfo>(editor)
        var accept = false
        editorShadow.setOnPerformActionListener { _, _ -> accept }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val item = checkNotNull(root.captureEditor())
            var regenerated = false
            service.javaClass.getDeclaredMethod("showToolResult", BubbleCapture::class.java,
                String::class.java, Function0::class.java, Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }.invoke(service, item, "there", { regenerated = true }, true, false)
            val card = field("inlineView") as View
            val scroll = views(card).filterIsInstance<android.widget.HorizontalScrollView>().single { it.parent === card }
            val icons = views(scroll).filterIsInstance<android.widget.ImageButton>()
            fun icon(en: String, ar: String) = icons.single { it.contentDescription.toString() in setOf(en, ar) }
            assertEquals(4, icons.size)
            val density = service.resources.displayMetrics.density
            val viewport = (96 * density).roundToInt()
            val height = (48 * density).roundToInt()
            scroll.measure(View.MeasureSpec.makeMeasureSpec(viewport, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            scroll.layout(0, 0, viewport, height)
            assertTrue(scroll.getChildAt(0).width > scroll.width)
            scroll.scrollTo(scroll.getChildAt(0).width, 0)
            assertTrue(scroll.scrollX > 0)
            icon("Regenerate", "إعادة إنشاء").performClick()
            assertTrue(regenerated)
            icon("Copy", "نسخ").performClick()
            assertEquals("there", service.getSystemService(android.content.ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text.toString())
            assertNotNull(icon("Gradual paste", "لصق تدريجي"))
            val apply = icon("Apply", "تطبيق")
            apply.performClick()
            assertSame(card, field("inlineView"))
            accept = true
            apply.performClick()
            assertNull(field("inlineView"))
            assertNull(field("panel"))
            assertTrue(editor.isFocused)
            assertEquals("hello there", editorShadow.performedActionsWithArgs.last().second
                .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
            editor.text = "hello there"
            (field("bubble") as View).performClick()
            chooseMode(service, "الوضع الافتراضي", "Default mode")
            labels(field("panel") as View).single {
                it.text.toString() in setOf("Undo last apply", "تراجع عن التطبيق")
            }.performClick()
            assertNull(field("panel"))
            assertEquals("hello world", editorShadow.performedActionsWithArgs.last().second
                .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
            editor.text = "hello world"
            editor.setTextSelection(6, 11)
            val paste = checkNotNull(item.gradualReplacement("there"))
            assertNotNull(paste(root, "the"))
            assertEquals("hello the", editorShadow.performedActionsWithArgs.last().second
                .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
            editor.text = "hello the"
            assertNotNull(paste(root, "re"))
            assertEquals("hello there", editorShadow.performedActionsWithArgs.last().second
                .getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE)?.toString())
            editor.text = "hello changed"
            val calls = editorShadow.performedActionsWithArgs.size
            assertNull(paste(root, "!"))
            assertEquals(calls, editorShadow.performedActionsWithArgs.size)
        } finally {
            controller.destroy()
        }
    }

    @Test fun createsAndSelectsBotInsideTheOverlay() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val repo = (context as com.example.BayanApplication).bayanRepository
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun views(view: View): List<View> = listOf(view) + when (view) {
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { views(view.getChildAt(it)) }
            else -> emptyList()
        }
        var id: Long? = null
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            (field("bubble") as View).performClick()
            chooseMode(service, "الوضع الافتراضي", "Default mode")
            val panel = field("panel") as View
            fun button(label: String): android.widget.Button {
                val arabic = mapOf("Create bot" to "إنشاء بوت", "Save and add" to "حفظ وإضافة")
                return views(panel).filterIsInstance<android.widget.Button>()
                    .single { it.text.toString() in setOf(label, arabic[label]) }
            }
            button("Create bot").performClick()
            val params = panel.layoutParams as WindowManager.LayoutParams
            assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            val frame = service.javaClass.getDeclaredMethod("screen").apply { isAccessible = true }
                .invoke(service) as Rect
            val keyboardTop = frame.top + frame.height() / 2
            val keyboard = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(keyboard).apply {
                setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
                setBoundsInScreen(Rect(frame.left, keyboardTop, frame.right, frame.bottom))
            }
            val serviceShadow = Shadow.extract<ShadowAccessibilityService>(service)
            serviceShadow.setWindows(listOf(keyboard))
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertTrue(params.y + params.height <= keyboardTop)
            serviceShadow.setWindows(emptyList())
            val inputs = views(panel).filterIsInstance<android.widget.EditText>()
            assertEquals(2, inputs.size)
            val save = button("Save and add")
            save.performClick()
            assertNotNull(inputs[0].error)
            inputs[0].setText("Overlay helper")
            save.performClick()
            assertNotNull(inputs[1].error)
            inputs[1].setText("Rewrite in a friendly tone")
            save.performClick()
            assertFalse(save.isEnabled)
            val deadline = System.nanoTime() + 5_000_000_000
            while (id == null && System.nanoTime() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                id = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty()
                    .firstOrNull()?.toLongOrNull()
                if (id == null) Thread.sleep(5)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val saved = kotlinx.coroutines.runBlocking { repo.customBots.first() }.single { it.id == id }
            assertEquals("Overlay helper", saved.name)
            assertEquals("Rewrite in a friendly tone", saved.prompt)
            assertFalse(saved.isPinnedToToolbar)
            assertTrue(params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            assertTrue(views(panel).filterIsInstance<TextView>().map { it.text.toString() }.toString(),
                views(panel).filterIsInstance<TextView>().any { it.text.toString() in setOf("Writing tools", "أدوات الكتابة") })
        } finally {
            controller.destroy()
            id?.let { botId -> kotlinx.coroutines.runBlocking { repo.deleteCustomBot(botId) } }
        }
    }

    @Test fun botSelectionSavesTheSelectedBotFromTheOverlay() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val repo = (context as com.example.BayanApplication).bayanRepository
        val id = kotlinx.coroutines.runBlocking {
            repo.saveCustomBot(name = "Test bubble tool", prompt = "Sample prompt",
                iconOption = com.example.data.model.BotIconOption.entries.first(), isPinnedToToolbar = false)
        }
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun buttons(view: View): List<TextView> = when (view) {
            is android.widget.Button -> listOf(view)
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
            else -> emptyList()
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            (field("bubble") as View).performClick()
            chooseMode(service, "الوضع الافتراضي", "Default mode")
            buttons(field("panel") as View).single {
                it.text.toString() in setOf("Add bots to tools", "إضافة بوت للأدوات")
            }.performClick()
            val deadline = System.nanoTime() + 5_000_000_000
            var bot: TextView? = null
            while (bot == null && System.nanoTime() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idle()
                val currentPanel = field("panel") as? View
                checkNotNull(currentPanel) { "Panel closed, latest message: ${org.robolectric.shadows.ShadowToast.getTextOfLatestToast()}" }
                bot = buttons(currentPanel).firstOrNull { it.text.toString() == "+ Test bubble tool" }
                if (bot == null) Thread.sleep(5)
            }
            checkNotNull(bot).performClick()
            assertTrue(id.toString() in prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty())
            buttons(field("panel") as View).single { it.text.toString() == "✓ Test bubble tool" }.performClick()
            assertFalse(id.toString() in prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty())
        } finally {
            controller.destroy()
            kotlinx.coroutines.runBlocking { repo.deleteCustomBot(id) }
        }
    }

    @Test fun foldedHandleKeepsItsColorAndLongPressWorksOnEitherEdge() {
        val prefs = BubblePreferences.get(context)
        val color = 0xFF25B8E4.toInt()
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true)
            .putInt(BubblePreferences.COLOR, color).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val handle = field("bubble") as View
            val frame = service.javaClass.getDeclaredMethod("screen").apply { isAccessible = true }.invoke(service) as Rect
            val density = service.resources.displayMetrics.density
            val bar = (10 * density).roundToInt()
            val touchWidth = (36 * density).roundToInt()
            val main = Shadows.shadowOf(Looper.getMainLooper())
            for (right in listOf(false, true)) {
                prefs.edit().putBoolean(BubblePreferences.RIGHT, right).commit()
                val params = handle.layoutParams as WindowManager.LayoutParams
                assertEquals(touchWidth, params.width)
                assertEquals(if (right) frame.right - touchWidth else frame.left, params.x)
                val background = handle.background as android.graphics.drawable.InsetDrawable
                val padding = Rect()
                background.getPadding(padding)
                assertEquals(if (right) touchWidth - bar else 0, padding.left)
                assertEquals(if (right) 0 else touchWidth - bar, padding.right)
                assertEquals(color, (background.drawable as android.graphics.drawable.GradientDrawable).color?.defaultColor)
                val x = if (right) params.x + params.width - bar / 2f else params.x + bar / 2f
                val y = params.y + params.height / 2f
                fun touch(action: Int, offset: Float = 0f) {
                    val now = android.os.SystemClock.uptimeMillis()
                    val event = MotionEvent.obtain(now, now, action, x + offset, y, 0)
                    try { handle.dispatchTouchEvent(event) } finally { event.recycle() }
                }
                touch(MotionEvent.ACTION_DOWN)
                touch(MotionEvent.ACTION_MOVE, if (right) -2f else 2f)
                main.idleFor(Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong()))
                val orbit = field("orbit") as View
                touch(MotionEvent.ACTION_UP)
                assertSame(orbit, field("orbit"))
                handle.performClick()
                main.idleFor(Duration.ofMillis(500))
                assertNull(field("orbit"))
                assertEquals(View.VISIBLE, handle.visibility)
            }
        } finally { controller.destroy() }
    }

    @Test fun orbitUsesTheSelectedBubbleColorAndUpdatesWhileOpen() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true)
            .putInt(BubblePreferences.COLOR, BubblePreferences.colors.first().toInt()).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            (field("bubble") as View).performClick()
            val menu = field("orbit") as android.view.ViewGroup
            fun assertColor(color: Int) {
                (1..3).forEach { index ->
                    val node = menu.getChildAt(index) as android.view.ViewGroup
                    val icon = node.getChildAt(0) as android.widget.ImageView
                    assertEquals(color, icon.imageTintList?.defaultColor)
                    val circle = icon.background as android.graphics.drawable.GradientDrawable
                    if (node.isSelected) assertEquals(
                        androidx.core.graphics.ColorUtils.blendARGB(color, android.graphics.Color.BLACK, .75f),
                        circle.color?.defaultColor)
                }
            }
            assertColor(BubblePreferences.colors.first().toInt())
            BubblePreferences.colors.forEach {
                prefs.edit().putInt(BubblePreferences.COLOR, it.toInt()).commit()
                assertSame(menu, field("orbit"))
                assertColor(it.toInt())
            }
        } finally { controller.destroy() }
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test fun webLinksOpenFromPreviewAndResultWhileTextSelectionRemainsAvailable() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        fun layout(card: View) {
            val params = card.layoutParams as WindowManager.LayoutParams
            card.measure(View.MeasureSpec.makeMeasureSpec(params.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(params.height, View.MeasureSpec.EXACTLY))
            card.layout(0, 0, params.width, params.height)
        }
        fun tapLink(view: TextView, expectedUrl: String) {
            val content = view.text as android.text.Spanned
            val span = content.getSpans(0, content.length, android.text.style.URLSpan::class.java).single()
            assertEquals(expectedUrl, span.url)
            assertEquals(0xFF3187F4.toInt(), view.linkTextColors.defaultColor)
            val offset = content.getSpanStart(span) + 4
            val line = view.layout.getLineForOffset(offset)
            val x = (view.layout.getPrimaryHorizontal(offset) + view.layout.getPrimaryHorizontal(offset + 1)) / 2 +
                view.totalPaddingLeft - view.scrollX
            val y = (view.layout.getLineTop(line) + view.layout.getLineBottom(line)) / 2f +
                view.totalPaddingTop - view.scrollY
            val linkMethod = Class.forName("com.example.bubble.AiBubbleService\$SelectableTextView")
                .getDeclaredMethod("linkAt", Float::class.javaPrimitiveType, Float::class.javaPrimitiveType).apply { isAccessible = true }
            assertSame("Link hit at $x,$y, layout=${view.layout.width}x${view.layout.height}, " +
                "line=$line bounds=${view.layout.getLineLeft(line)}..${view.layout.getLineRight(line)} " +
                "offset=${view.layout.getOffsetForHorizontal(line, x - view.totalPaddingLeft + view.scrollX)} " +
                "span=${content.getSpanStart(span)}..${content.getSpanEnd(span)} padding=${view.totalPaddingLeft},${view.totalPaddingTop}",
                span, linkMethod.invoke(view, x, y))
            val now = android.os.SystemClock.uptimeMillis()
            for ((action, time) in listOf(MotionEvent.ACTION_DOWN to now, MotionEvent.ACTION_UP to now + 50)) {
                val event = MotionEvent.obtain(now, time, action, x, y, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            val intent = checkNotNull(Shadows.shadowOf(service.application).nextStartedActivity) { "No browser intent; selection=${view.selectionStart}..${view.selectionEnd}, focus=${view.hasWindowFocus()}" }
            assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
            assertEquals(expectedUrl, intent.data.toString())
            assertTrue(intent.hasCategory(android.content.Intent.CATEGORY_BROWSABLE))
            assertTrue(intent.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val sourceText = "Open https://example.com/path here"
            val node = AccessibilityNodeInfo.obtain(TextView(context), 17).apply {
                packageName = context.packageName
                isVisibleToUser = true
                setBoundsInScreen(Rect(40, 40, 300, 100))
                text = sourceText
            }
            val item = checkNotNull(node.captureAt(80, 60))
            service.javaClass.getDeclaredMethod("showInline", BubbleCapture::class.java, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }.invoke(service, item, false)
            val preview = checkNotNull(field("inlineView")) as View
            layout(preview)
            val original = viewsIn(preview).filterIsInstance<TextView>().single { it.text.toString() == sourceText }
            tapLink(original, "https://example.com/path")
            assertSame(preview, field("inlineView"))
            assertNull(field("panel"))
            assertTrue(original.performLongClick())
            val part = sourceText.indexOf("example")
            android.text.Selection.setSelection(original.text as android.text.Spannable, part, part + 7)
            buttonsIn(preview).single { it.text.toString() in setOf("Copy selection", "نسخ المحدد") }.performClick()
            assertEquals("example", service.getSystemService(android.content.ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text.toString())
            assertNull(Shadows.shadowOf(service.application).nextStartedActivity)

            val translation = "Read https://example.org/page now"
            service.javaClass.getDeclaredMethod("showToolResult", BubbleCapture::class.java, String::class.java,
                Function0::class.java, Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
                .apply { isAccessible = true }.invoke(service, item, translation, null, false, true)
            val result = checkNotNull(field("inlineView")) as View
            layout(result)
            val resultText = viewsIn(result).filterIsInstance<TextView>().single { it.text.toString() == translation }
            val resultOriginal = viewsIn(result).filterIsInstance<TextView>().single { it.text.toString() == sourceText }
            tapLink(resultText, "https://example.org/page")
            val resultSpan = (resultOriginal.text as android.text.Spanned)
                .getSpans(0, resultOriginal.length(), android.text.style.URLSpan::class.java).single()
            assertEquals("https://example.com/path", resultSpan.url)
            for ((view, expected) in listOf(resultText to "Read", resultOriginal to "Open")) {
                assertTrue(view.isTextSelectable)
                assertTrue(view.performLongClick())
                android.text.Selection.setSelection(view.text as android.text.Spannable, 0, 4)
                val content = view.parent as android.view.ViewGroup
                val selectionControls = content.getChildAt(content.indexOfChild(view) + 1)
                assertEquals(View.VISIBLE, selectionControls.visibility)
                buttonsIn(selectionControls).single { it.text.toString() in setOf("Copy selection", "نسخ المحدد") }.performClick()
                assertEquals(expected, service.getSystemService(android.content.ClipboardManager::class.java)
                    .primaryClip?.getItemAt(0)?.text.toString())
            }
        } finally { controller.destroy() }
    }

    @Test fun openOrbitSurvivesKeyboardGeometryChange() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(service)
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val frame = service.javaClass.getDeclaredMethod("screen").apply { isAccessible = true }.invoke(service) as Rect
            (field("bubble") as View).performClick()
            val menu = field("orbit") as View
            val top = frame.top + frame.height() * 2 / 3
            val keyboard = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(keyboard).apply {
                setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD)
                setBoundsInScreen(Rect(frame.left, top, frame.right, frame.bottom))
            }
            Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(keyboard))
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            assertSame(menu, field("orbit"))
            assertEquals(View.INVISIBLE, (field("bubble") as View).visibility)
            val params = menu.layoutParams as WindowManager.LayoutParams
            assertEquals(top, params.y + params.height)
            menu.measure(View.MeasureSpec.makeMeasureSpec(params.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(params.height, View.MeasureSpec.EXACTLY))
            menu.layout(0, 0, params.width, params.height)
            val choices = viewsIn(menu).filter { it.isClickable && it.contentDescription?.toString() in
                setOf("Translate only", "Default mode", "Floating chat", "ترجمة فقط", "الوضع الافتراضي", "الدردشة العائمة") }
            assertEquals(3, choices.size)
            assertTrue(choices.all { it.top >= 0 && it.bottom <= params.height })
        } finally { controller.destroy() }
    }

    @Test fun orbitKeepsAllTargetsInsideSmallAndLargeFramesAndDispatchesOnlyOnce() {
        fun px(dp: Int) = (dp * context.resources.displayMetrics.density).roundToInt()
        for ((w, h) in listOf(320 to 480, 640 to 240, 800 to 1100, 320 to 192)) {
            for (right in listOf(true, false)) for (y in listOf(0, h / 2, h)) {
                var clicks = 0
                val menu = AssistantOrbit(context, right, px(y), px(56), false, right,
                    {}, false, { clicks++ }, { clicks++ }, { clicks++ })
                menu.measure(View.MeasureSpec.makeMeasureSpec(px(w), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(px(h), View.MeasureSpec.EXACTLY))
                menu.layout(0, 0, px(w), px(h))
                val rects = mutableListOf<Rect>()
                repeat(4) { index ->
                    val rect = Rect().also { menu.getChildAt(index).getHitRect(it) }
                    assertTrue(Rect(0, 0, px(w), px(h)).contains(rect))
                    assertTrue(rect.width() >= px(48) && rect.height() >= px(48))
                    assertTrue(rects.none { Rect.intersects(it, rect) })
                    rects += rect
                }
                menu.getChildAt(1).performClick()
                menu.getChildAt(2).performClick()
                assertEquals(1, clicks)
            }
        }
    }

    @Config(qualifiers = "ar-ldrtl")
    @Test fun radialLensModesMirrorAroundEitherScreenEdge() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val handle = field("bubble") as View
            for (right in listOf(true, false)) {
                prefs.edit().putBoolean(BubblePreferences.RIGHT, right).commit()
                assertTrue(handle.performLongClick())
                val panel = field("orbit") as View
                val params = panel.layoutParams as WindowManager.LayoutParams
                repeat(2) {
                    panel.measure(View.MeasureSpec.makeMeasureSpec(params.width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(params.height, View.MeasureSpec.EXACTLY))
                    panel.layout(0, 0, params.width, params.height)
                }
                val menu = viewsIn(panel).single { it.tag == "lens_modes_menu" } as android.view.ViewGroup
                assertEquals(4, menu.childCount)
                val top = menu.getChildAt(1)
                val middle = menu.getChildAt(2)
                val bottom = menu.getChildAt(3)
                assertTrue(top.top < middle.top && middle.top < bottom.top)
                assertEquals(top.left, bottom.left)
                assertTrue(if (right) middle.left < top.left else middle.left > top.left)
                assertTrue(listOf(top, middle, bottom).all {
                    it.width >= (48 * service.resources.displayMetrics.density).roundToInt() &&
                        it.height >= (48 * service.resources.displayMetrics.density).roundToInt() &&
                        !it.contentDescription.isNullOrBlank()
                })
                handle.performClick()
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
                assertNull(field("orbit"))
            }
        } finally {
            controller.destroy()
        }
    }

    @Config(qualifiers = "ar-ldrtl")
    @Test fun longPressOpensLensModesAndOnlyAutomaticCaptureSendsText() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun option(ar: String, en: String) = viewsIn(field("orbit") as View)
            .single { it.isClickable && it.contentDescription?.toString()?.let { text ->
                text.startsWith(ar) || text.startsWith(en)
            } == true }
        val main = Shadows.shadowOf(Looper.getMainLooper())
        fun idleUntil(condition: () -> Boolean) {
            val deadline = System.nanoTime() + 5_000_000_000
            while (!condition() && System.nanoTime() < deadline) {
                main.idle()
                Thread.sleep(5)
            }
        }
        val holdTime = Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong())
        val source = AccessibilityNodeInfo.obtain(TextView(context), 4).apply {
            packageName = context.packageName
            isVisibleToUser = true
            setBoundsInScreen(Rect(86, 90, 116, 120))
            text = "Target line"
        }
        val window = AccessibilityWindowInfo.obtain()
        Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
            setType(AccessibilityWindowInfo.TYPE_APPLICATION)
            setBoundsInScreen(Rect(0, 0, 300, 500))
            setRoot(source)
        }
        Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window))
        val sent = mutableListOf<Triple<String, com.example.data.model.BuiltinBotAction?, String>>()
        val reply = kotlinx.coroutines.CompletableDeferred<String>()
        service.executeTool = { _, text, action, language, _, _ ->
            sent += Triple(text, action, language.code)
            reply.await()
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val handle = field("bubble") as View
            val params = handle.layoutParams as WindowManager.LayoutParams
            fun touch(action: Int, dx: Float = 0f) {
                val time = android.os.SystemClock.uptimeMillis()
                val event = MotionEvent.obtain(time, time, action, params.x + params.width / 2f + dx,
                    params.y + params.height / 2f, 0)
                try { handle.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            val drop = service.javaClass.getDeclaredMethod("inspectDrop", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }

            touch(MotionEvent.ACTION_DOWN)
            touch(MotionEvent.ACTION_CANCEL)
            main.idleFor(holdTime)
            assertNull(field("panel"))
            touch(MotionEvent.ACTION_DOWN)
            val tolerance = maxOf(ViewConfiguration.get(service).scaledTouchSlop,
                (12 * service.resources.displayMetrics.density).roundToInt())
            touch(MotionEvent.ACTION_MOVE, dx = -(tolerance - 1f))
            main.idleFor(holdTime)
            val menu = field("orbit") as View
            val menuParams = menu.layoutParams as WindowManager.LayoutParams
            assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, menuParams.type)
            assertTrue(menuParams.x <= params.x && menuParams.x + menuParams.width >= params.x + params.width)
            touch(MotionEvent.ACTION_UP)
            assertSame(menu, field("orbit"))
            main.idleFor(Duration.ofMillis(500))
            menu.measure(View.MeasureSpec.makeMeasureSpec(menuParams.width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(menuParams.height, View.MeasureSpec.EXACTLY))
            val automatic = option("ترجمة فقط", "Translate only")
            val default = option("الوضع الافتراضي", "Default mode")
            val floatingChat = option("الدردشة العائمة", "Floating chat")
            assertTrue(default.isSelected)
            val iconSize = (48 * service.resources.displayMetrics.density).roundToInt()
            for (option in listOf(automatic, default, floatingChat)) {
                val image = viewsIn(option).filterIsInstance<android.widget.ImageView>().single()
                assertNotNull(image.drawable)
                assertTrue(image.layoutParams.width >= iconSize)
                assertEquals(image.layoutParams.width, image.layoutParams.height)
            }
            chooseMode(service, "ترجمة فقط", "Translate only")
            main.idle()
            assertFalse(prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false))
            val french = com.example.data.model.TargetTranslateLanguage.entries.single { it.code == "fr" }
            buttonsIn(field("panel") as View).single {
                val label = it.text.toString()
                label.contains(french.labelAr) || label.contains(french.labelEn)
            }.performClick()
            assertTrue(prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false))
            assertTrue(sent.isEmpty())
            // Editable text uses the default preview even when the field cannot be written to.
            source.isEditable = true
            source.isFocused = true
            assertTrue(checkNotNull(source.captureAt(100, 100)).fromEditor)
            drop.invoke(service, 100, 100)
            main.idle()
            assertEquals("RESULT_INLINE", field("state").toString())
            val editorPreview = field("inlineView") as View
            assertTrue(viewsIn(editorPreview).filterIsInstance<TextView>().any { it.text.toString() == "Target line" })
            assertTrue(sent.isEmpty())
            assertTrue(prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false))
            // Close the preview and capture ordinary text. The saved mode takes effect again.
            val outside = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            try { editorPreview.dispatchTouchEvent(outside) } finally { outside.recycle() }
            source.isEditable = false
            source.isFocused = false
            drop.invoke(service, 100, 100)
            idleUntil { sent.isNotEmpty() }
            assertEquals(listOf(Triple("Target line", com.example.data.model.BuiltinBotAction.TRANSLATE, "fr")), sent)
            assertEquals("LOADING_INLINE", field("state").toString())
            reply.complete("Ligne cible")
            main.idle()
            val scroll = (field("inlineView") as android.view.ViewGroup).getChildAt(0) as android.widget.ScrollView
            fun text(label: String) = viewsIn(scroll).filterIsInstance<TextView>().single { it.text.toString() == label }
            text("Ligne cible")
            text("Target line")
            val clipboard = service.getSystemService(android.content.ClipboardManager::class.java)
            fun icon(ar: String, en: String) = viewsIn(scroll).filterIsInstance<android.widget.ImageButton>()
                .single { it.contentDescription.toString() in setOf(ar, en) }
            val originalCopy = icon("نسخ الأصل", "Copy original")
            val translationCopy = icon("نسخ الترجمة", "Copy translation")
            assertNotEquals(checkNotNull(originalCopy.imageTintList).defaultColor, checkNotNull(translationCopy.imageTintList).defaultColor)
            val contents = scroll.getChildAt(0) as android.widget.LinearLayout
            val separator = viewsIn(scroll).single { it.tag == "translation_section_divider" }
            val translationText = text("Ligne cible")
            val originalText = text("Target line")
            assertTrue(contents.indexOfChild(translationText) < contents.indexOfChild(separator))
            assertTrue(contents.indexOfChild(separator) < contents.indexOfChild(originalText))
            originalCopy.performClick()
            assertEquals("Target line", clipboard.primaryClip?.getItemAt(0)?.text.toString())
            translationCopy.performClick()
            assertEquals("Ligne cible", clipboard.primaryClip?.getItemAt(0)?.text.toString())
            val resultCard = field("inlineView") as View
            icon("تحديد الترجمة", "Select Translation").performClick()
            resultCard.viewTreeObserver.javaClass.getDeclaredMethod("dispatchOnWindowFocusChange", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(resultCard.viewTreeObserver, true)
            main.idle()
            assertEquals(0, translationText.selectionStart)
            assertEquals(translationText.length(), translationText.selectionEnd)
            val outsideWhileSelecting = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            try { resultCard.dispatchTouchEvent(outsideWhileSelecting) } finally { outsideWhileSelecting.recycle() }
            assertSame(resultCard, field("inlineView"))
            val copySelection = buttonsIn(scroll).single { it.text.toString() in setOf("نسخ المحدد", "Copy selection") && it.isShown }
            android.text.Selection.setSelection(translationText.text as android.text.Spannable, 0, 5)
            copySelection.performClick()
            assertEquals("Ligne", clipboard.primaryClip?.getItemAt(0)?.text.toString())
            icon("تحديد النص الأصلي", "Select Original text").performClick()
            resultCard.viewTreeObserver.javaClass.getDeclaredMethod("dispatchOnWindowFocusChange", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(resultCard.viewTreeObserver, true)
            main.idle()
            assertEquals(0, originalText.selectionStart)
            assertEquals(originalText.length(), originalText.selectionEnd)
            buttonsIn(scroll).single { it.text.toString() in setOf("إنهاء التحديد", "Done selecting") && it.isShown }.performClick()

            handle.performLongClick()
            chooseMode(service, "الدردشة العائمة", "Floating chat")
            assertNotNull(field("chatCard"))
            assertTrue(prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false))
            handle.performLongClick()
            assertTrue(option("ترجمة فقط", "Translate only").isSelected)
            chooseMode(service, "الوضع الافتراضي", "Default mode")
            handle.performClick()
            drop.invoke(service, 100, 100)
            main.idle()
            assertEquals(1, sent.size)
            assertFalse(prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false))
            val preview = (field("inlineView") as android.view.ViewGroup).getChildAt(0) as TextView
            assertEquals("Target line", preview.text.toString())

            prefs.edit().putString(BubblePreferences.TRANSLATION_TARGET, "removed-language").commit()
            handle.performLongClick()
            chooseMode(service, "ترجمة فقط", "Translate only")
            drop.invoke(service, 100, 100)
            idleUntil { !prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false) }
            assertNull(prefs.getString(BubblePreferences.TRANSLATION_TARGET, null))
            assertEquals(1, sent.size)
            assertEquals("RESULT_INLINE", field("state").toString())
            prefs.edit().putStringSet(BubblePreferences.TOOLS,
                (com.example.data.model.BuiltinBotAction.entries.map { it.id } + BubbleExtraTool.entries.map { it.id }).toSet()
            ).commit()
            handle.performClick()
            val tools = buttonsIn(field("panel") as View).filterNot { it.text.toString() == "×" }
            assertTrue(tools.any { it.text.toString() in setOf("تلخيص", "Summarize") })
            tools.forEach { assertTrue(it.text.toString(), it.compoundDrawablesRelative.any { icon -> icon != null }) }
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
        fun views(view: View): List<View> = listOf(view) + when (view) {
            is android.view.ViewGroup -> (0 until view.childCount).flatMap { views(view.getChildAt(it)) }
            else -> emptyList()
        }
        fun quickAction(en: String, ar: String): View = views(field("inlineView") as View)
            .filterIsInstance<android.widget.ImageButton>().single { it.contentDescription.toString() in setOf(en, ar) }
        val source = AccessibilityNodeInfo.obtain(TextView(context), 4).apply {
            packageName = context.packageName
            isVisibleToUser = true
            setBoundsInScreen(Rect(86, 90, 116, 120))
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
        var submittedAction: com.example.data.model.BuiltinBotAction? = null
        val translatedLabel = "مدير MT Manager"
        var response = kotlinx.coroutines.CompletableDeferred<String>()
        service.executeTool = { _, text, action, language, _, _ ->
            assertEquals("Target line", text)
            submittedAction = action
            submitted = language.code
            response.await()
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            val drop = service.javaClass.getDeclaredMethod("inspectDrop", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                .apply { isAccessible = true }
            drop.invoke(service, 100, 100)
            val looper = Shadows.shadowOf(Looper.getMainLooper())
            assertEquals("RESULT_INLINE", field("state")?.toString())
            // Copy directly from the source preview without opening the tools or sending a request.
            val preview = field("inlineView") as View
            val previewParams = preview.layoutParams as WindowManager.LayoutParams
            preview.measure(View.MeasureSpec.makeMeasureSpec(previewParams.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(previewParams.height, View.MeasureSpec.EXACTLY))
            preview.layout(0, 0, previewParams.width, previewParams.height)
            val previewDivider = views(preview).single { it.tag == "lens_card_divider" }
            val selectable = labels(preview).single { it.text.toString() == "Target line" }
            val previewActions = views(preview).filterIsInstance<android.widget.HorizontalScrollView>().single { it.isShown }
            assertTrue(previewDivider.height > 0)
            assertEquals(0xFF4285F4.toInt(), (previewDivider.background as android.graphics.drawable.ColorDrawable).color)
            assertEquals(selectable.bottom, previewDivider.top)
            assertEquals(previewDivider.bottom, previewActions.top)
            assertTrue(selectable.isTextSelectable)
            fun selectionAction(root: View, en: String, ar: String) =
                labels(root).single { it.text.toString() in setOf(en, ar) }

            val previewCopySelection = selectionAction(preview, "Copy selection", "نسخ المحدد")
            assertFalse(previewCopySelection.isShown)
            val selection = selectable.text as android.text.Spannable
            quickAction("Select text", "تحديد النص").performClick()
            preview.viewTreeObserver.javaClass.getDeclaredMethod("dispatchOnWindowFocusChange", Boolean::class.javaPrimitiveType).apply { isAccessible = true }.invoke(preview.viewTreeObserver, true)
            looper.idle()
            assertEquals(0, selectable.selectionStart)
            assertEquals(selectable.length(), selectable.selectionEnd)
            assertTrue(previewCopySelection.isShown)
            val outsideWhileSelecting = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_OUTSIDE, 0f, 0f, 0)
            try { preview.dispatchTouchEvent(outsideWhileSelecting) } finally { outsideWhileSelecting.recycle() }
            assertSame(preview, field("inlineView"))
            selectionAction(preview, "Done selecting", "إنهاء التحديد").performClick()
            assertFalse(previewCopySelection.isShown)
            assertTrue(selectable.performLongClick())
            assertTrue(selectable.isFocusableInTouchMode)
            android.text.Selection.setSelection(selection, 0, 6)
            assertTrue(previewCopySelection.isShown)
            selectionAction(preview, "Select all", "تحديد الكل").performClick()
            assertEquals(0, selectable.selectionStart)
            assertEquals("Target line".length, selectable.selectionEnd)
            android.text.Selection.setSelection(selection, 6, 0)
            previewCopySelection.performClick()
            assertEquals("Target", service.getSystemService(android.content.ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text.toString())
            assertFalse(previewCopySelection.isShown)
            assertFalse(selectable.isFocusableInTouchMode)
            android.text.Selection.setSelection(selection, 0, 6)
            var finished = false
            val mode = object : android.view.ActionMode() {
                override fun finish() { finished = true }
                override fun invalidate() {}
                override fun setTitle(title: CharSequence?) {}
                override fun setTitle(resId: Int) {}
                override fun setSubtitle(subtitle: CharSequence?) {}
                override fun setSubtitle(resId: Int) {}
                override fun setCustomView(view: View?) {}
                override fun getTitle(): CharSequence? = null
                override fun getSubtitle(): CharSequence? = null
                override fun getCustomView(): View? = null
                override fun getMenu(): android.view.Menu? = null
                override fun getMenuInflater(): android.view.MenuInflater = android.view.MenuInflater(context)
            }
            val selectionParams = preview.layoutParams as WindowManager.LayoutParams
            assertTrue(selectionParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            assertFalse(selectable.isFocusableInTouchMode)
            assertTrue(selectable.performLongClick())
            assertTrue(selectable.isFocusableInTouchMode)
            assertEquals(0, selectionParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            assertTrue(selectionParams.flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM != 0)
            val copyItem = java.lang.reflect.Proxy.newProxyInstance(
                android.view.MenuItem::class.java.classLoader, arrayOf(android.view.MenuItem::class.java)
            ) { _, method, _ -> if (method.name == "getItemId") android.R.id.copy else null } as android.view.MenuItem
            assertTrue(selectable.customSelectionActionModeCallback.onActionItemClicked(mode, copyItem))
            assertTrue(finished)
            selectable.customSelectionActionModeCallback.onDestroyActionMode(mode)
            assertFalse(selectable.isFocusableInTouchMode)
            assertTrue(selectionParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            assertEquals(0, selectionParams.flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
            assertEquals("Target", service.getSystemService(android.content.ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text.toString())
            assertSame(preview, field("inlineView"))
            quickAction("Copy original text", "نسخ النص الأصلي").performClick()
            val directClip = checkNotNull(service.getSystemService(android.content.ClipboardManager::class.java).primaryClip)
            assertEquals("Target line", directClip.getItemAt(0).text.toString())
            assertFalse(directClip.description.extras?.getBoolean(com.example.ime.SENSITIVE_CLIP_KEY) == true)
            assertNull(field("panel"))
            assertNull(field("inlineView"))
            assertNull(submitted)
            drop.invoke(service, 100, 100)
            // Dispatch the real touch sequence; performClick() alone bypasses TextView focus handling.
            val freshPreview = field("inlineView") as View
            val freshParams = freshPreview.layoutParams as WindowManager.LayoutParams
            freshPreview.measure(View.MeasureSpec.makeMeasureSpec(freshParams.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(freshParams.height, View.MeasureSpec.EXACTLY))
            freshPreview.layout(0, 0, freshParams.width, freshParams.height)
            val previewText = labels(freshPreview).single { it.text.toString() == "Target line" }
            assertFalse(previewText.isFocusableInTouchMode)
            val x = previewText.left + previewText.width / 2f
            val y = previewText.top + previewText.height / 2f
            val downAt = android.os.SystemClock.uptimeMillis()
            fun tap(action: Int, at: Long) {
                val event = MotionEvent.obtain(downAt, at, action, x, y, 0)
                try { freshPreview.dispatchTouchEvent(event) } finally { event.recycle() }
            }
            tap(MotionEvent.ACTION_DOWN, downAt)
            tap(MotionEvent.ACTION_UP, downAt + 60)
            looper.idle()
            val tools = checkNotNull(field("panel")) { "First touch on preview did not open tools" } as View
            val toolsText = labels(tools).single { it.text.toString() == "Target line" }
            assertTrue(toolsText.isTextSelectable)
            assertTrue(toolsText.performLongClick())
            val toolsParams = tools.layoutParams as WindowManager.LayoutParams
            assertEquals(0, toolsParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            android.text.Selection.setSelection(toolsText.text as android.text.Spannable, 7, 11)
            val toolsCopySelection = selectionAction(tools, "Copy selection", "نسخ المحدد")
            assertTrue(toolsCopySelection.isShown)
            toolsCopySelection.performClick()
            assertFalse(toolsCopySelection.isShown)
            assertEquals("line", service.getSystemService(android.content.ClipboardManager::class.java)
                .primaryClip?.getItemAt(0)?.text.toString())
            assertTrue(toolsParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            assertSame(tools, field("panel"))
            labels(field("panel") as View).single { it.text.toString() in setOf("Copy original", "نسخ الأصل") }.performClick()
            val clipboard = service.getSystemService(android.content.ClipboardManager::class.java)
            val copied = checkNotNull(clipboard.primaryClip)
            assertEquals("Target line", copied.getItemAt(0).text.toString())
            assertFalse(copied.description.extras?.getBoolean(com.example.ime.SENSITIVE_CLIP_KEY) == true)
            assertNull(field("panel"))
            assertNull(submitted)

            drop.invoke(service, 100, 100)
            quickAction("Translate text", "ترجمة النص").performClick()
            assertNotNull(field("panel"))
            assertNull(submitted)
            labels(field("panel") as View).first { it.text.toString().contains("French") ||
                it.text.toString().contains("الفرنسية") }.performClick()
            val deadline = System.nanoTime() + 5_000_000_000
            while (submitted == null && System.nanoTime() < deadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals("fr", submitted)
            assertEquals(com.example.data.model.BuiltinBotAction.TRANSLATE, submittedAction)
            assertTrue(labels(field("inlineView") as View).any { it.text.toString().endsWith("Target line") })
            shadow.setWindows(emptyList())
            service.onAccessibilityEvent(AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED))
            response.complete(translatedLabel)
            looper.idle()
            val resultCard = field("inlineView") as View
            assertTrue(labels(resultCard).any { it.text.toString() == translatedLabel })
            val resultParams = resultCard.layoutParams as WindowManager.LayoutParams
            assertTrue(resultParams.width < 240 * service.resources.displayMetrics.density)
            assertTrue(resultParams.height <= 360 * service.resources.displayMetrics.density)
            resultCard.measure(View.MeasureSpec.makeMeasureSpec(resultParams.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(resultParams.height, View.MeasureSpec.EXACTLY))
            resultCard.layout(0, 0, resultParams.width, resultParams.height)
            val shortText = views(resultCard).filterIsInstance<android.widget.ScrollView>().single()
            val shortControls = views(resultCard).filterIsInstance<android.widget.HorizontalScrollView>().single { it.parent === resultCard }
            val resultDivider = views(resultCard).single { it.tag == "lens_card_divider" }
            assertTrue(resultDivider.height > 0)
            assertEquals(0xFF4285F4.toInt(), (resultDivider.background as android.graphics.drawable.ColorDrawable).color)
            assertEquals(shortText.bottom, resultDivider.top)
            assertEquals(resultDivider.bottom, shortControls.top)
            assertTrue(shortText.bottom <= shortControls.top)
            assertTrue(shortControls.bottom <= resultCard.height)
            val label = labels(shortText).single { it.text.toString() == translatedLabel }
            assertTrue(label.isTextSelectable)
            assertEquals(View.TEXT_ALIGNMENT_CENTER, label.textAlignment)
            val lastLine = label.lineCount - 1
            assertEquals(translatedLabel.length, label.layout.getLineEnd(lastLine))
            assertTrue(shortText.getChildAt(0).height <= shortText.height)
            assertTrue(resultParams.width >= (220 * service.resources.displayMetrics.density).roundToInt())

            val translationButtons = views(shortControls).filterIsInstance<android.widget.ImageButton>()
            val firstEdge = translationButtons.minOf { it.left }
            val lastEdge = translationButtons.maxOf { it.right }
            assertTrue(kotlin.math.abs(firstEdge - (shortControls.width - lastEdge)) <= 1)
            assertEquals(1, translationButtons.map { it.colorFilter }.distinct().size)
            val regenerateIndex = translationButtons.indexOfFirst { it.contentDescription.toString() in setOf("Regenerate", "إعادة إنشاء") }
            assertTrue(regenerateIndex >= 0)
            assertTrue(labels(shortText).any { it.text.toString() == "Target line" })
            // Regeneration uses the original selection even if the pinned preference changes.
            BubblePreferences.get(context).edit().putString(BubblePreferences.TRANSLATION_TARGET, "de").commit()
            shadow.setWindows(listOf(window))
            submitted = null
            translationButtons[regenerateIndex].performClick()
            val regenDeadline = System.nanoTime() + 5_000_000_000
            while (submitted == null && System.nanoTime() < regenDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals("fr", submitted)
            assertEquals(com.example.data.model.BuiltinBotAction.TRANSLATE, submittedAction)
            assertTrue(labels(field("inlineView") as View).any { it.text.toString() == translatedLabel })
            BubblePreferences.get(context).edit().remove(BubblePreferences.TRANSLATION_TARGET).commit()

            val longResult = "هذه نتيجة طويلة للترجمة يجب أن تظهر كاملة داخل البطاقة.\n".repeat(40) + "نهاية النص"
            val item = checkNotNull(source.captureAt(100, 100))
            val showResult = service.javaClass.getDeclaredMethod("showToolResult", BubbleCapture::class.java,
                String::class.java, Function0::class.java, Boolean::class.javaPrimitiveType, Boolean::class.javaPrimitiveType).apply { isAccessible = true }
            val iconPrefs = BubblePreferences.get(context)
            iconPrefs.edit().putBoolean(BubblePreferences.COLORED_CARD_ICONS, true).commit()
            for (regenerate in listOf(null, { Unit })) {
                showResult.invoke(service, item, longResult, regenerate, regenerate != null, false)
                val longCard = field("inlineView") as View
                val params = longCard.layoutParams as WindowManager.LayoutParams
                longCard.measure(View.MeasureSpec.makeMeasureSpec(params.width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(params.height, View.MeasureSpec.EXACTLY))
                longCard.layout(0, 0, params.width, params.height)
                val scroll = views(longCard).filterIsInstance<android.widget.ScrollView>().single()
                val text = labels(scroll).first { it.text.toString() == longResult }
                assertEquals(text.text.length, text.layout.getLineEnd(text.lineCount - 1))
                assertTrue(scroll.height > 0)
                val controls = views(longCard).filterIsInstance<android.widget.HorizontalScrollView>().single { it.parent === longCard }
                val divider = views(longCard).single { it.tag == "lens_card_divider" }
                assertEquals(scroll.bottom, divider.top)
                assertEquals(divider.bottom, controls.top)
                assertTrue(divider.height > 0)
                assertTrue(scroll.bottom <= controls.top)
                assertTrue(controls.bottom <= longCard.height)
                assertTrue(labels(scroll).filterNot { it is Button }.all { it.textAlignment == View.TEXT_ALIGNMENT_CENTER })
                if (regenerate != null) {
                    val icons = views(controls).filterIsInstance<android.widget.ImageButton>()
                    assertTrue(icons.size > 1)
                    assertEquals(icons.size, icons.map { it.colorFilter }.distinct().size)
                }
                scroll.scrollTo(0, scroll.getChildAt(0).height)
                assertTrue("Viewport ${scroll.height}, content ${scroll.getChildAt(0).height}", scroll.scrollY > 0)
                assertEquals(scroll.getChildAt(0).height, scroll.scrollY + scroll.height)
                assertTrue(scroll.bottom <= controls.top)
            }
            iconPrefs.edit().remove(BubblePreferences.COLORED_CARD_ICONS).commit()

            shadow.setWindows(listOf(window))
            submitted = null
            drop.invoke(service, 100, 100)
            (field("bubble") as View).performClick()
            labels(field("panel") as View).single {
                it.text.toString() in setOf("Fixed translation language", "لغة الترجمة الثابتة")
            }.performClick()
            labels(field("panel") as View).first { it.text.toString().contains("French") ||
                it.text.toString().contains("الفرنسية") }.performClick()
            assertEquals("fr", BubblePreferences.get(context).getString(BubblePreferences.TRANSLATION_TARGET, null))
            assertNull(submitted)
            (field("bubble") as View).performClick()
            drop.invoke(service, 100, 100)
            quickAction("Translate text", "ترجمة النص").performClick()
            assertNull(field("panel"))
            val pinnedDeadline = System.nanoTime() + 5_000_000_000
            while (submitted == null && System.nanoTime() < pinnedDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals("fr", submitted)
            assertEquals(com.example.data.model.BuiltinBotAction.TRANSLATE, submittedAction)
            assertTrue(labels(field("inlineView") as View).any { it.text.toString() == translatedLabel })

            // Tools always ask for a language, even when the preview has a pinned target.
            submitted = null
            submittedAction = null
            drop.invoke(service, 100, 100)
            labels(field("inlineView") as View).single { it.text.toString() == "Target line" }.performClick()
            labels(field("panel") as View).single { it.text.toString() in setOf("Translate", "ترجمة") }.performClick()
            assertNull(submitted)
            labels(field("panel") as View).first {
                it.text.toString().contains("German") || it.text.toString().contains("الألمانية")
            }.performClick()
            val toolDeadline = System.nanoTime() + 5_000_000_000
            while (submitted == null && System.nanoTime() < toolDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals("de", submitted)
            assertEquals("fr", BubblePreferences.get(context).getString(BubblePreferences.TRANSLATION_TARGET, null))

            submittedAction = null
            drop.invoke(service, 100, 100)
            quickAction("Correct grammar", "تصحيح القواعد").performClick()
            assertNull(field("panel"))
            val grammarDeadline = System.nanoTime() + 5_000_000_000
            while (submittedAction == null && System.nanoTime() < grammarDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals(com.example.data.model.BuiltinBotAction.GRAMMAR, submittedAction)

            val comparison = labels(field("inlineView") as View)
            fun assertHighlight(text: CharSequence, word: String, color: Int) {
                val styled = text as android.text.Spanned
                val span = styled.getSpans(0, styled.length, android.text.style.ForegroundColorSpan::class.java)
                    .first { it.foregroundColor == color &&
                        styled.subSequence(styled.getSpanStart(it), styled.getSpanEnd(it)).toString() == word }
                assertEquals(color, span.foregroundColor)
            }
            assertHighlight(comparison.first { it.text.toString() == translatedLabel }.text,
                "مدير", 0xFF20B99B.toInt())
            assertHighlight(comparison.first { it.text.toString().endsWith("Target line") }.text,
                "Target", 0xFFEF5350.toInt())
            val resultIcons = views(field("inlineView") as View).filterIsInstance<android.widget.ImageButton>()
            assertFalse(resultIcons.any { it.contentDescription.toString() in setOf("Apply", "تطبيق", "Gradual paste", "لصق تدريجي") })
            submittedAction = null
            resultIcons.single { it.contentDescription.toString() in setOf("Regenerate", "إعادة إنشاء") }.performClick()
            val retryDeadline = System.nanoTime() + 5_000_000_000
            while (submittedAction == null && System.nanoTime() < retryDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals(com.example.data.model.BuiltinBotAction.GRAMMAR, submittedAction)

            submittedAction = null
            response = kotlinx.coroutines.CompletableDeferred()
            drop.invoke(service, 100, 100)
            shadow.setWindows(emptyList())
            quickAction("Correct grammar", "تصحيح القواعد").performClick()
            val snapshotDeadline = System.nanoTime() + 5_000_000_000
            while (submittedAction == null && System.nanoTime() < snapshotDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals(com.example.data.model.BuiltinBotAction.GRAMMAR, submittedAction)
            assertTrue(labels(field("inlineView") as View).any { it.text.toString().endsWith("Target line") })
            response.completeExceptionally(java.io.IOException("Test provider failure"))
            looper.idle()
            assertEquals("RESULT_INLINE", field("state")?.toString())
            assertTrue(labels(field("inlineView") as View).any { it.text.toString() == "Target line" })

            response = kotlinx.coroutines.CompletableDeferred(translatedLabel)
            submittedAction = null
            quickAction("Translate text", "ترجمة النص").performClick()
            val vanishedSourceDeadline = System.nanoTime() + 5_000_000_000
            while (submittedAction == null && System.nanoTime() < vanishedSourceDeadline) {
                looper.idle()
                Thread.sleep(5)
            }
            assertEquals(com.example.data.model.BuiltinBotAction.TRANSLATE, submittedAction)
            assertTrue(labels(field("inlineView") as View).any { it.text.toString() == translatedLabel })

        } finally {
            controller.destroy()
        }
    }
}
