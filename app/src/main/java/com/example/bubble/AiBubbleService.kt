package com.example.bubble

import android.accessibilityservice.AccessibilityService
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.os.PersistableBundle
import android.text.TextUtils
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.BayanApplication
import com.example.data.model.AiProviderConfig
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.TranslationProviderType
import com.example.data.model.visibleKeyboardBots
import com.example.data.remote.AiTranslationService
import com.example.ime.SENSITIVE_CLIP_KEY
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.hypot

class AiBubbleService : AccessibilityService() {
    private val app get() = application as BayanApplication
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val prefs by lazy { BubblePreferences.get(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { closePanel() }
    private var isAr = false
    private val locked get() = getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
        !getSystemService(PowerManager::class.java).isInteractive

    private var bubble: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var panel: ScrollView? = null
    private var body: LinearLayout? = null
    private var lens = false
    private var touchingBubble = false
    private var draggingBubble = false
    private var dragMode = BubbleDragMode.LENS
    private var dragX = 0
    private var dragY = 0
    private var pulse: ObjectAnimator? = null
    private var focusPulse: ObjectAnimator? = null
    private var insideEditor = false
    private val checkEditorFocus = Runnable {
        val focused = runCatching { root()?.hasFocusedBubbleEditor() == true }.getOrDefault(false)
        val entering = focused && !insideEditor
        insideEditor = focused
        if (entering && !touchingBubble && !draggingBubble && panel == null && !lens) {
            startEditorFocusPulse()
        } else if (!focused) stopEditorFocusPulse()
    }
    private val detectDragMode = Runnable {
        if (draggingBubble) {
            val params = bubbleParams
            dragMode = runCatching {
                params?.let { root()?.dragModeAt(it.x + it.width / 2, it.y + it.height / 2) }
            }.getOrNull() ?: BubbleDragMode.LENS
            stopRecognitionPulse()
            styleBubble()
        }
    }
    private var lastFrame: Rect? = null
    private var legacyInsets: WindowInsets? = null
    private val updateGeometry = Runnable { styleBubble() }
    private var capture: BubbleCapture? = null
    private var work: Job? = null
    private var request: AiTranslationService.WritingToolRequest? = null
    private var connected = false
    private var languageObserver: Job? = null

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != BubblePreferences.RIGHT && key != BubblePreferences.POSITION) refreshBubble()
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) removeBubble() else refreshBubble()
        }
    }

    override fun onServiceConnected() {
        if (!connected) {
            connected = true
            isAr = resources.configuration.locales[0].language == "ar"
            languageObserver = scope.launch {
                app.settingsRepository.appUiLanguageFlow.catch { emit(if (isAr) "ar" else "en") }.collect { language ->
                    val arabic = language == "ar"
                    if (arabic != isAr) {
                        isAr = arabic
                        closePanel()
                        styleBubble()
                    }
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(prefsListener)
            ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_ON)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        refreshBubble()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        stopDragAnalysis()
        closePanel()
        if (connected) {
            refreshBubble()
            bubble?.requestApplyInsets()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (locked) {
            removeBubble()
            return
        }
        // React to window changes only. Never read event text or a text-changed event.
        val source = capture
        if (source != null && focusedApplication()?.id != source.windowId) closePanel()
        val windowChanged = event?.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (bubble == null) refreshBubble()
        else if (windowChanged) scheduleGeometryUpdate()
        if (bubble != null && (windowChanged || event?.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED)) {
            handler.removeCallbacks(checkEditorFocus)
            handler.postDelayed(checkEditorFocus, 70)
        }
    }

    override fun onInterrupt() { closePanel() }

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }

    private fun disconnect() {
        if (connected) {
            connected = false
            languageObserver?.cancel()
            languageObserver = null
            prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            unregisterReceiver(screenReceiver)
        }
        removeBubble()
    }

    private fun refreshBubble() {
        if (!connected || locked || !prefs.getBoolean(BubblePreferences.ENABLED, false)) {
            removeBubble()
            return
        }
        if (bubble != null) { styleBubble(); return }
        val frame = screen()
        val size = fitBubbleSize(dp(BubblePreferences.size(prefs)), frame)
        val tabWidth = minOf(dp(16), size)
        val params = windowParams(tabWidth, size)
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        params.x = if (right) (frame.right - tabWidth).coerceAtLeast(frame.left) else frame.left
        params.y = bubbleDockY(frame, size, prefs.getFloat(BubblePreferences.POSITION, .44f))
        val view = TextView(this).apply {
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            elevation = dp(7).toFloat()
            setOnApplyWindowInsetsListener { _, insets ->
                legacyInsets = insets
                scheduleGeometryUpdate()
                insets
            }
            setOnClickListener { if (panel == null) openPanel(read { it.captureEditor() }) else closePanel() }
            setOnTouchListener(makeDragListener(params))
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return
        bubble = view
        bubbleParams = params
        lastFrame = frame
        view.requestApplyInsets()
        styleBubble()
    }

    private fun styleBubble() {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        val color = prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor)
        val opacity = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100)
        val expanded = lens || draggingBubble
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        view.text = when {
            draggingBubble && dragMode == BubbleDragMode.EDITOR -> "⌕|"
            draggingBubble -> "⌕"
            lens -> "⌖"
            else -> ""
        }
        view.contentDescription = if (draggingBubble && dragMode == BubbleDragMode.EDITOR) {
            wording("حقل إدخال", "Input field")
        } else if (lens || draggingBubble) wording("عدسة النص، اسحبها فوق النص", "Text lens, drag over text")
            else wording("أدوات الكتابة بالذكاء الاصطناعي", "AI writing tools")
        view.background = if (expanded) {
            shape(color, 100, ColorUtils.setAlphaComponent(Color.WHITE, 155))
        } else {
            val rounded = dp(8).toFloat()
            val left = if (right) rounded else 0f
            val outerRight = if (right) 0f else rounded
            GradientDrawable().apply {
                setColor(color)
                cornerRadii = floatArrayOf(left, left, outerRight, outerRight, outerRight, outerRight, left, left)
            }
        }
        view.setTextColor(if (ColorUtils.calculateLuminance(color) > .46) Color.BLACK else Color.WHITE)
        if (pulse == null) view.alpha = opacity / 100f
        val frame = screen()
        val preferredSize = BubblePreferences.size(prefs)
        val size = fitBubbleSize(dp(if (draggingBubble) minOf(preferredSize, 44) else preferredSize), frame)
        view.textSize = bubbleLabelSize(size / resources.displayMetrics.density)
        val width = if (expanded) size else minOf(dp(16), size)
        if (params.width != width || params.height != size || frame != lastFrame) {
            lastFrame = frame
            params.width = width
            params.height = size
            if (touchingBubble) {
                move(params, params.x, params.y)
            } else {
                val fraction = prefs.getFloat(BubblePreferences.POSITION, .44f)
                move(params, if (right) frame.right - width else frame.left, bubbleDockY(frame, size, fraction))
            }
        }
    }

    private fun makeDragListener(params: WindowManager.LayoutParams): View.OnTouchListener {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var pointer = MotionEvent.INVALID_POINTER_ID
        return View.OnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchingBubble = true
                    stopEditorFocusPulse()
                    downX = event.rawX
                    downY = event.rawY
                    draggingBubble = false
                    dragMode = BubbleDragMode.LENS
                    pointer = event.getPointerId(0)
                }
                MotionEvent.ACTION_MOVE -> if (event.getPointerId(0) == pointer) {
                    if (!draggingBubble && hypot(event.rawX - downX, event.rawY - downY) > slop) {
                        draggingBubble = true
                        closePanel()
                        styleBubble()
                    }
                    if (draggingBubble) {
                        placeDragIndicator(params, event.rawX.toInt(), event.rawY.toInt())
                        handler.removeCallbacks(detectDragMode)
                        handler.postDelayed(detectDragMode, 120)
                        startRecognitionPulse()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    touchingBubble = false
                    if (draggingBubble && event.getPointerId(0) == pointer) {
                        placeDragIndicator(params, event.rawX.toInt(), event.rawY.toInt())
                        handler.removeCallbacks(detectDragMode)
                        // Fresh hit test at release; the debounced preview never reads the text.
                        val picked = read { it.captureAt(dragX, dragY) }
                        stopRecognitionPulse()
                        rememberDock(params, dragX, dragY)
                        lens = false
                        draggingBubble = false
                        styleBubble()
                        restoreDock(params)
                        openPanel(picked, lensMiss = picked == null)
                    } else if (event.getPointerId(0) == pointer) {
                        restoreDock(params)
                        v.performClick()
                    }
                    pointer = MotionEvent.INVALID_POINTER_ID
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                    pointer = MotionEvent.INVALID_POINTER_ID
                    touchingBubble = false
                    draggingBubble = false
                    stopDragAnalysis()
                    styleBubble()
                    restoreDock(params)
                }
            }
            true
        }
    }

    private fun placeDragIndicator(params: WindowManager.LayoutParams, x: Int, y: Int) {
        val frame = screen()
        val gap = dp(18)
        val above = y - gap - params.height
        move(params, x - params.width / 2, if (above >= frame.top) above else y + gap)
        // Use the displayed lens center after the finger offset and safe-frame clamping.
        dragX = params.x + params.width / 2
        dragY = params.y + params.height / 2
    }

    private fun animationsAllowed(): Boolean =
        if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled()
        else Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

    private fun startEditorFocusPulse() {
        val view = bubble ?: return
        if (!animationsAllowed()) return
        stopEditorFocusPulse()
        // Shrink only the drawing on the existing tab, never its window or touch target.
        focusPulse = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, .94f, 1f).apply {
            duration = 200
            start()
        }
    }

    private fun stopEditorFocusPulse() {
        focusPulse?.cancel()
        focusPulse = null
        bubble?.scaleX = 1f
    }

    private fun startRecognitionPulse() {
        val view = bubble ?: return
        if (pulse != null || !animationsAllowed()) return
        val opacity = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100) / 100f
        pulse = ObjectAnimator.ofFloat(view, View.ALPHA, opacity, opacity * .88f).apply {
            duration = 150
            repeatMode = ValueAnimator.REVERSE
            repeatCount = 1
            start()
        }
    }

    private fun stopRecognitionPulse() {
        pulse?.cancel()
        pulse = null
        bubble?.alpha = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100) / 100f
    }

    private fun stopDragAnalysis() {
        handler.removeCallbacks(detectDragMode)
        stopRecognitionPulse()
    }

    private fun restoreDock(params: WindowManager.LayoutParams) {
        val frame = screen()
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        val fraction = prefs.getFloat(BubblePreferences.POSITION, .44f)
        move(params, if (right) frame.right - params.width else frame.left, bubbleDockY(frame, params.height, fraction))
    }

    private fun scheduleGeometryUpdate() {
        handler.removeCallbacks(updateGeometry)
        handler.post(updateGeometry)
    }

    private fun move(params: WindowManager.LayoutParams, x: Int, y: Int) {
        val frame = screen()
        params.x = x.coerceIn(frame.left, (frame.right - params.width).coerceAtLeast(frame.left))
        params.y = y.coerceIn(frame.top, (frame.bottom - params.height).coerceAtLeast(frame.top))
        bubble?.let { runCatching { wm.updateViewLayout(it, params) } }
    }

    private fun rememberDock(params: WindowManager.LayoutParams, x: Int, y: Int) {
        val frame = screen()
        val right = snapBubbleRight(x, frame)
        val range = (frame.height() - params.height).coerceAtLeast(1)
        prefs.edit().putBoolean(BubblePreferences.RIGHT, right)
            .putFloat(BubblePreferences.POSITION, ((y - params.height / 2 - frame.top).toFloat() / range).coerceIn(0f, 1f)).apply()

    }

    private fun focusedApplication(): AccessibilityWindowInfo? = windows.firstOrNull {
        it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused
    }

    private fun root(): AccessibilityNodeInfo? {
        if (locked || !prefs.getBoolean(BubblePreferences.ENABLED, false)) return null
        // Avoid reading through a focused system dialog or a secure input window.
        if (windows.any { it.isFocused && it.type != AccessibilityWindowInfo.TYPE_APPLICATION &&
                it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }) return null
        val window = focusedApplication() ?: return null
        val root = window.root ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (pkg == packageName || pkg == "android" || pkg == "com.android.settings" ||
            pkg == "com.android.systemui" || pkg.endsWith(".permissioncontroller") ||
            pkg.endsWith(".packageinstaller")
        ) return null
        return root
    }

    private inline fun read(block: (AccessibilityNodeInfo) -> BubbleCapture?): BubbleCapture? =
        runCatching { root()?.let(block) }.getOrNull()

    private fun removeBubble() {
        handler.removeCallbacks(checkEditorFocus)
        insideEditor = false
        stopEditorFocusPulse()
        stopDragAnalysis()
        closePanel()
        bubble?.let { runCatching { wm.removeViewImmediate(it) } }
        bubble = null
        bubbleParams = null
        touchingBubble = false
        draggingBubble = false
        lastFrame = null
        legacyInsets = null
        handler.removeCallbacks(updateGeometry)
        lens = false
    }

    private fun openPanel(source: BubbleCapture?, lensMiss: Boolean = false) {
        stopEditorFocusPulse()
        stopDragAnalysis()
        closePanel()
        if (locked || bubble == null) return
        capture = source
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(16), dp(10), dp(16), dp(14))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            background = shape(backgroundColor, 22)
            clipToOutline = true
            elevation = dp(10).toFloat()
            addView(content)
        }
        val frame = screen()
        val height = minOf(dp(520), frame.height() * 2 / 3)
        val width = minOf(dp(560), frame.width())
        val params = windowParams(width, height)
        params.x = frame.left + (frame.width() - width) / 2
        params.y = frame.bottom - height
        if (runCatching { wm.addView(scroll, params) }.isFailure) {
            capture = null
            return
        }
        panel = scroll
        body = content
        lens = false
        styleBubble()
        handler.postDelayed(expire, 120_000)
        showTools(lensMiss)
    }

    private fun closePanel() {
        handler.removeCallbacks(expire)
        request?.cancel()
        request = null
        work?.cancel()
        work = null
        capture = null
        body?.removeAllViews()
        body = null
        panel?.let { runCatching { wm.removeViewImmediate(it) } }
        panel = null
    }

    @Suppress("DEPRECATION")
    private fun screen(): Rect {
        val frame = if (Build.VERSION.SDK_INT >= 30) {
            val metrics = wm.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.systemGestures()
            )
            metrics.bounds.let {
                Rect(it.left + insets.left, it.top + insets.top, it.right - insets.right, it.bottom - insets.bottom)
            }
        } else {
            val metrics = DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }
            val insets = legacyInsets
            val gestures = if (Build.VERSION.SDK_INT >= 29) insets?.systemGestureInsets else null
            val cutout = if (Build.VERSION.SDK_INT >= 28) insets?.displayCutout else null
            Rect(
                maxOf(insets?.stableInsetLeft ?: 0, gestures?.left ?: 0, cutout?.safeInsetLeft ?: 0),
                maxOf(insets?.stableInsetTop ?: dp(24), gestures?.top ?: 0, cutout?.safeInsetTop ?: 0),
                metrics.widthPixels - maxOf(insets?.stableInsetRight ?: 0, gestures?.right ?: 0, cutout?.safeInsetRight ?: 0),
                metrics.heightPixels - maxOf(insets?.stableInsetBottom ?: dp(48), gestures?.bottom ?: 0, cutout?.safeInsetBottom ?: 0)
            )
        }
        // The non-focusable overlay may not receive IME insets. Use only docked keyboard
        // geometry from accessibility windows, without accessing any keyboard nodes or text.
        val keyboard = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
            ?.let { window -> Rect().also(window::getBoundsInScreen) }
        return bubbleFrameAboveKeyboard(frame, keyboard)
    }

    private fun windowParams(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        if (Build.VERSION.SDK_INT >= 30) setFitInsetsTypes(0) // The usable screen rectangle already excludes these insets.
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + .5f).toInt()
    private fun wording(ar: String, en: String) = if (isAr) ar else en
    private val dark get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private val backgroundColor get() = if (dark) 0xFF191C24.toInt() else 0xFFFCFBFF.toInt()
    private val cardColor get() = if (dark) 0xFF2B3041.toInt() else 0xFFEAEFFF.toInt()
    private val textColor get() = if (dark) 0xFFF1F3FB.toInt() else 0xFF191C24.toInt()

    private fun shape(color: Int, radius: Int, outline: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (outline != null) setStroke(dp(2), outline)
    }

    private fun resetBody(title: String) {
        val content = body ?: return
        content.removeAllViews()
        panel?.scrollTo(0, 0)
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(textView(title, 20, bold = true), LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(button("×", ::closePanel).apply {
            textSize = 24f
            contentDescription = wording("إغلاق", "Close")
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        content.addView(header)
    }

    private fun showTools(lensMiss: Boolean = false) {
        resetBody(wording("أدوات الكتابة", "Writing tools"))
        val item = capture
        if (item == null) {
            message(
                if (lensMiss) wording("لا يوجد نص متاح عند هذه النقطة.", "No accessible text at that point.")
                else wording("ضع المؤشر في حقل نص أو استخدم العدسة لقراءة نص ظاهر.", "Focus a text field or use the lens on visible text.")
            )
            actions(listOf(wording("قراءة الحقل النشط", "Read focused field") to {
                capture = read { it.captureEditor() }
                if (capture == null) showError(wording("لا يوجد نص متاح في الحقل النشط.", "No text available in the focused field."))
                else showTools()
            }))
        } else {
            preview(item.text, if (item.canApply) wording("النص القابل للتحرير", "Editable text") else wording("النص الأصلي", "Original text"))
            actions(listOf(wording("نسخ الأصل", "Copy original") to { copy(item.text) }))
        }
        actions(listOf(wording("⌖  عدسة النص", "⌖  Text lens") to {
            closePanel()
            lens = true
            styleBubble()
            notifyUser(wording("اسحب الفقاعة ثم أفلتها فوق النص", "Drag the bubble and release over text"))
        }))
        if (item == null) return

        val selected = prefs.getStringSet(BubblePreferences.TOOLS, BubblePreferences.defaultTools).orEmpty()
        val buttons = BuiltinBotAction.entries.filter { it.id in selected }.map { action ->
            val name = wording(action.labelAr, action.labelEn)
            name to {
                if (action == BuiltinBotAction.TRANSLATE) showLanguages()
                else prepare(name, action = action)
            }
        }.toMutableList()
        BubbleExtraTool.entries.filter { it.id in selected }.forEach { tool ->
            val name = wording(tool.ar, tool.en)
            buttons += name to { prepare(name, bot = CustomBotItem(name = name, prompt = tool.prompt)) }
        }
        actions(buttons)
        val selectedBots = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()
        if (selectedBots.isNotEmpty()) {
            loadPanel {
                val repo = app.bayanRepository
                val bots = visibleKeyboardBots(repo.customBots.first(), repo.botGroups.first())
                if (capture !== item || panel == null) return@loadPanel
                actions(bots.filter { it.id.toString() in selectedBots }.map { bot ->
                    bot.name to { prepare(bot.name, bot = bot) }
                })
            }
        }
    }

    private fun showLanguages() {
        val item = capture ?: return
        work?.cancel()
        resetBody(wording("لغة الترجمة", "Translation language"))
        actions(listOf(wording("رجوع", "Back") to { work?.cancel(); showTools() }))
        loadPanel {
            val settings = app.settingsRepository
            val config = settings.aiConfigFlow.first()
            val custom = settings.customTranslationLanguagesFlow.first()
            if (capture !== item || panel == null) return@loadPanel
            val languages = (listOf(config.defaultTargetLanguage) + TargetTranslateLanguage.quickChoices +
                custom + TargetTranslateLanguage.entries).distinctBy { it.code }
            actions(languages.map { language ->
                "${language.flagEmoji} ${wording(language.labelAr, language.labelEn)}" to {
                    prepare(wording("ترجمة", "Translate"), BuiltinBotAction.TRANSLATE, language)
                }
            })
        }
    }

    private fun prepare(
        title: String,
        action: BuiltinBotAction? = null,
        target: TargetTranslateLanguage? = null,
        bot: CustomBotItem? = null
    ) {
        val item = capture ?: return
        work?.cancel()
        resetBody(title)
        loadPanel {
            val config = app.settingsRepository.aiConfigFlow.first()
            if (capture !== item || panel == null) return@loadPanel
            val provider = if (action == BuiltinBotAction.TRANSLATE && config.translationProvider != TranslationProviderType.USE_AI) {
                wording(config.translationProvider.displayNameAr, config.translationProvider.displayNameEn)
            } else config.activeDisplayName
            message(wording("سيُرسل النص المعروض إلى: $provider", "The displayed text will be sent to: $provider"))
            if (target != null) message(wording(target.labelAr, target.labelEn))
            if (bot?.knowledgeSources?.isNotEmpty() == true) message(wording(
                "تُرسل أيضًا المراجع التي أضفتها إلى هذا البوت.",
                "The references you added to this bot will also be sent."
            ))
            actions(listOf(
                wording("إرسال إلى المزوّد", "Send to provider") to { runTool(title, item, config, action, target, bot) },
                wording("رجوع", "Back") to { showTools() }
            ))
            preview(item.text, wording("النص المراد إرساله", "Text to send"))
        }
    }

    private fun runTool(
        title: String, item: BubbleCapture, config: AiProviderConfig, action: BuiltinBotAction?,
        language: TargetTranslateLanguage?, bot: CustomBotItem?
    ) {
        val sameWindow = runCatching {
            root()?.let(item::isCurrentSource) == true
        }.getOrDefault(false)
        if (capture !== item || !sameWindow) {
            closePanel()
            return
        }
        work?.cancel()
        request?.cancel()
        val currentRequest = app.aiTranslationService.newWritingToolRequest()
        request = currentRequest
        resetBody(title)
        message(wording("جارٍ تجهيز النتيجة…", "Preparing the result…"))
        actions(listOf(wording("إلغاء الطلب", "Cancel request") to {
            currentRequest.cancel()
            work?.cancel()
            request = null
            showTools()
        }))
        work = scope.launch {
            try {
                val result = if (bot != null) currentRequest.run(item.text, bot, config)
                else currentRequest.run(item.text, checkNotNull(action), language ?: config.defaultTargetLanguage, config)
                if (request !== currentRequest || capture !== item || panel == null) return@launch
                request = null
                if (result.isBlank() || result.length > MAX_BUBBLE_TEXT) {
                    showError(wording("النتيجة فارغة أو طويلة جدًا.", "The result is empty or too long."))
                } else showResult(title, item, result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request === currentRequest && capture === item && panel != null) {
                    request = null
                    showError(wording("تعذّر إكمال العملية. تحقّق من اتصالك وإعدادات المزوّد.", "Could not finish. Check your connection and provider settings."))
                }
            }
        }
    }

    private fun showResult(title: String, item: BubbleCapture, result: String) {
        resetBody(title)
        val buttons = mutableListOf<Pair<String, () -> Unit>>()
        if (item.canApply) buttons += wording("تطبيق", "Apply") to {
            val applied = runCatching { root()?.let { item.applyTo(it, result) } == true }.getOrDefault(false)
            if (applied) {
                closePanel()
                notifyUser(wording("تم تطبيق النص", "Text applied"))
            } else notifyUser(wording("تغيّر الحقل أو لا يسمح بالاستبدال. يمكنك نسخ النتيجة.", "The field changed or does not allow replacement. You can copy the result."))
        }
        buttons += wording("نسخ النتيجة", "Copy result") to { copy(result) }
        buttons += wording("نسخ الأصل", "Copy original") to { copy(item.text) }
        buttons += wording("رجوع", "Back") to { showTools() }
        preview(result, wording("النتيجة", "Result"))
        actions(buttons)
        preview(item.text, wording("الأصل", "Original"))
    }

    private fun loadPanel(load: suspend () -> Unit) {
        work = scope.launch {
            try {
                load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (panel != null) showError(wording("تعذّر تحميل إعدادات الأدوات.", "Could not load tool settings."))
            }
        }
    }

    private fun showError(error: String) {
        resetBody(wording("أدوات الكتابة", "Writing tools"))
        message(error)
        actions(listOf(wording("رجوع", "Back") to { showTools() }))
    }

    private fun copy(value: String) {
        if (locked) return
        val clip = ClipData.newPlainText(wording("فقاعة بيان", "Bayan Bubble"), value)
        // Keep this explicitly copied text out of Bayan's clipboard history and Android's preview.
        clip.description.extras = PersistableBundle().apply {
            putBoolean(SENSITIVE_CLIP_KEY, true)
        }
        val copied = runCatching { getSystemService(ClipboardManager::class.java).setPrimaryClip(clip) }.isSuccess
        if (!copied) notifyUser(wording("تعذّر النسخ", "Could not copy"))
        else if (Build.VERSION.SDK_INT < 33) notifyUser(wording("تم النسخ", "Copied"))
    }

    private fun notifyUser(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun message(text: String) {
        body?.addView(textView(text, 14).apply { setPadding(0, dp(8), 0, dp(5)) })
    }

    private fun preview(value: String, title: String) {
        message(title)
        body?.addView(textView(value, 16).apply {
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = shape(cardColor, 14)
            maxLines = 5
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { maxLines = if (maxLines == 5) Int.MAX_VALUE else 5 }
        }, LinearLayout.LayoutParams(-1, -2))
        message(wording("اضغط على النص لتوسيعه", "Tap the text to expand it"))
    }

    private fun actions(items: List<Pair<String, () -> Unit>>) {
        val content = body ?: return
        items.chunked(2).forEach { group ->
            val row = LinearLayout(this)
            group.forEach { (title, click) ->
                row.addView(button(title, click), LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins(dp(3), dp(4), dp(3), dp(2))
                })
            }
            if (group.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f))
            content.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun button(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        setTextColor(this@AiBubbleService.textColor)
        background = shape(cardColor, 14)
        stateListAnimator = null
        minHeight = dp(48)
        minimumWidth = 0
        minWidth = 0
        setPadding(dp(7), dp(4), dp(7), dp(4))
        setOnClickListener { action() }
    }

    private fun textView(value: String, size: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(this@AiBubbleService.textColor)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
}
