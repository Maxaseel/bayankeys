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
import android.net.Uri
import android.content.pm.ActivityInfo
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.KeyEvent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.os.PersistableBundle
import android.text.Selection
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.URLSpan
import android.text.util.Linkify
import android.text.style.ForegroundColorSpan
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.InputType
import android.text.InputFilter
import android.util.DisplayMetrics
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.ViewTreeObserver
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.widget.doAfterTextChanged
import com.example.BayanApplication
import com.example.R
import com.example.data.model.AiProviderConfig
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode
import com.example.data.model.BuiltinBotAction
import com.example.data.model.BotIconOption
import com.example.data.model.CustomBotItem
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.visibleKeyboardBots
import com.example.data.remote.AiTranslationService
import com.example.ime.GradualPasteEngine
import com.example.ime.BUBBLE_CLIP_KEY
import com.example.ocr.OcrPreferences
import com.example.ocr.hasTrustedOcrEngine
import com.example.ocr.supportsOcrLines
import com.example.ocr.captureOcrArea
import com.example.ocr.recognizeOcrArea
import com.example.ocr.requestLegacyCapture
import com.example.ui.ChatMessage
import com.example.ui.parsedAssistant
import com.example.util.DiffKind
import com.example.util.DiffSegment
import com.example.util.WordDiffUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val DOCKED_HANDLE_WIDTH_DP = 10
private const val DOCKED_TOUCH_WIDTH_DP = 36
private const val DOCKED_HANDLE_CORNER_DP = 8
private const val DRAG_LENS_SIZE_DP = 40


private const val CAPTURE_FLASH_MS = 260L
private const val CAPTURE_HOLD_MS = 200L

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
    private var dragLens: DragLensView? = null
    private var dragFrame: Rect? = null
    private var panel: ScrollView? = null
    private var orbit: AssistantOrbit? = null
    private var botEditorPanel: ScrollView? = null
    private var botSaveJob: Job? = null
    private var body: LinearLayout? = null
    private var activeDragPointer = MotionEvent.INVALID_POINTER_ID
    private val touchingBubble get() = activeDragPointer != MotionEvent.INVALID_POINTER_ID
    private val openLensModesOnHold = Runnable {
        if (touchingBubble && !draggingBubble) bubble?.performLongClick()
    }
    private enum class OverlayState { DOCKED, DRAG_LENS, LOADING_INLINE, RESULT_INLINE }
    private var state = OverlayState.DOCKED
    private val draggingBubble get() = state == OverlayState.DRAG_LENS
    private var inlineView: View? = null
    private var inlineSource: BubbleCapture? = null
    private var captureFlash: View? = null
    private val hideCaptureFlash = Runnable { clearCaptureFlash() }
    private var shimmer: ValueAnimator? = null
    private var dragMode = BubbleDragMode.LENS
    private var dragX = 0
    private var dragY = 0
    private var dragLensSize = 0
    private var dragLensAbove = true
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    private var dragProgress = 1f
    private var focusPulse: ObjectAnimator? = null
    private var dockAnimation: ValueAnimator? = null
    private var savingDock = false
    private var insideEditor = false
    private val checkEditorFocus = Runnable {
        val focused = runCatching { root()?.hasFocusedBubbleEditor() == true }.getOrDefault(false)
        val entering = focused && !insideEditor
        insideEditor = focused
        if (entering && !touchingBubble && dockAnimation == null && panel == null && state == OverlayState.DOCKED) {
            startEditorFocusPulse()
        } else if (!focused) stopEditorFocusPulse()
    }
    private var captureReady = false
    private var lastLensDiagnostic: String? = null
    private val ocrPreferences by lazy { OcrPreferences(this) }
    private val ocrMutex = Mutex()
    private var ocrWork: Job? = null
    private val windowEpoch = MutableStateFlow(0L)
    private val updateDragPreview = Runnable {
        if (draggingBubble) {
            val target = runCatching { targetAt(dragX, dragY) }.getOrNull()
            val hit = runCatching { target?.root?.bubbleHitAt(dragX, dragY) }.getOrNull()
            dragMode = if (hit == BubbleHit.Blocked) BubbleDragMode.BLOCKED else BubbleDragMode.LENS
            dragLens?.previewText = (hit as? BubbleHit.Text)?.capture?.text
                ?.take(160)?.replace('\n', ' ')?.replace('\r', ' ')
            if (com.example.BuildConfig.DEBUG) {
                val state = "target=${target?.root?.packageName ?: "none"} hit=${hit?.javaClass?.simpleName ?: "none"} preview=${dragLens?.previewText != null}"
                if (lastLensDiagnostic != state) {
                    android.util.Log.d("BayanA11y", "lens $state")
                    lastLensDiagnostic = state
                }
            }
            captureReady = target != null && hit != null && hit != BubbleHit.Blocked
            dragLens?.captureReady = captureReady
            updateLensLabel()
        }
    }

    private fun waitForCaptureHold() {
        captureReady = false
        dragLens?.apply {
            this.captureReady = false
            previewText = null
        }
        dragMode = BubbleDragMode.LENS
        updateLensLabel()
        handler.removeCallbacks(updateDragPreview)
        handler.postDelayed(updateDragPreview, CAPTURE_HOLD_MS)
    }

    private var lastFrame: Rect? = null
    private var legacyInsets: WindowInsets? = null
    private val updateGeometry = Runnable {
        val frame = screen()
        if (frame != (if (draggingBubble) dragFrame else lastFrame)) {
            if (draggingBubble) {
                // The drop target moved (for example, the keyboard appeared).
                // Ignore the rest of this gesture and restore the saved edge.
                endDrag()
            }
            styleBubble(screenFrame = frame)
        }
        updateOrbitGeometry(frame)
        // The panel can need reflow even when the bubble's bounds are unchanged.
        updatePanelGeometry(frame)
        updateChatGeometry(frame)
    }
    private var capture: BubbleCapture? = null
    private var undoLastApply: ((AccessibilityNodeInfo) -> Boolean)? = null
    private var work: Job? = null
    private var toolWork: Job? = null
    private var inlineBotWork: Job? = null
    private var gradualWork: Job? = null
    private val expireInline = Runnable { closeInline() }
    private var request: AiTranslationService.WritingToolRequest? = null
    internal var executeTool: suspend (
        AiTranslationService.WritingToolRequest, String, BuiltinBotAction?, TargetTranslateLanguage,
        CustomBotItem?, AiProviderConfig
    ) -> String = { call, text, action, language, bot, config ->
        if (bot != null) call.run(text, bot, config)
        else call.run(text, checkNotNull(action), language, config)
    }
    private var connected = false
    private var languageObserver: Job? = null
    private var appearanceObserver: Job? = null
    private var appearanceMode = ThemeMode.DARK
    private var appearanceStyle = AppBackgroundStyle.WARM
    private var appliedAppearance: BubbleAppearance? = null
    private var lastConfiguration: Configuration? = null

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == BubblePreferences.COLOR) {
            orbit?.setAccentColor(prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor))
        }
        if (!savingDock && key != BubblePreferences.CUSTOM_BOTS &&
            key != BubblePreferences.PREVIEW_BOTS && key != BubblePreferences.TRANSLATION_TARGET &&
            key != BubblePreferences.TOOLS && key != BubblePreferences.AUTO_TRANSLATE) refreshBubble()
    }

    private val chatMotionObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) { updateChatIndicator() }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) removeBubble() else refreshBubble()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (com.example.BuildConfig.DEBUG) {
            val info = runCatching { serviceInfo }.getOrNull()
            val count = runCatching { windows.size }.getOrDefault(0)
            android.util.Log.d("BayanA11y", "connected windows=$count serviceInfo=${info != null} events=${info?.eventTypes} flags=${info?.flags}")
        }
        if (!connected) {
            connected = true
            lastConfiguration = Configuration(resources.configuration)
            isAr = resources.configuration.locales[0].language == "ar"
            languageObserver = scope.launch {
                app.settingsRepository.appUiLanguageFlow.catch { emit(if (isAr) "ar" else "en") }.collect { language ->
                    val arabic = language == "ar"
                    if (arabic != isAr) {
                        isAr = arabic
                        // Keep an active form or tool panel intact while the language
                        // preference is loaded asynchronously.
                        styleBubble()
                    }
                }
            }
            appearanceObserver = scope.launch {
                combine(app.settingsRepository.appThemeModeFlow, app.settingsRepository.appBackgroundStyleFlow) { mode, style ->
                    mode to style
                }.distinctUntilChanged().collect { (mode, style) ->
                    appearanceMode = mode
                    appearanceStyle = style
                    updateAppearance(resources.configuration)
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(prefsListener)
            contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false, chatMotionObserver)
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
        val changes = lastConfiguration?.diff(newConfig) ?: 0
        lastConfiguration = Configuration(newConfig)
        updateAppearance(newConfig)
        // A theme-only switch should not discard an active result or editor.
        if (changes != 0 && changes and ActivityInfo.CONFIG_UI_MODE != 0 &&
            changes and ActivityInfo.CONFIG_UI_MODE.inv() == 0) return
        val reopenChat = chatCard != null
        hideLensChat()
        cancelOcr()
        dockAnimation?.end()
        endDrag()
        closeInline()
        closePanel()
        if (connected) {
            refreshBubble()
            bubble?.requestApplyInsets()
            if (reopenChat && bubble != null) showLensChat()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Text/focus updates from our card cannot change an external capture target.
        if (chatCard != null && event != null && event.packageName?.toString() == packageName &&
            event.eventType in setOf(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED, AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED,
                AccessibilityEvent.TYPE_VIEW_FOCUSED)) return
        if (com.example.BuildConfig.DEBUG) {
            val root = runCatching { rootInActiveWindow }.getOrNull()
            try {
                android.util.Log.d("BayanA11y", "event type=${event?.eventType} pkg=${event?.packageName} root=${root?.packageName}")
            } finally {
                root?.releaseNode()
            }
        }
        if (locked) {
            removeBubble()
            return
        }
        // React to window, focus and caret changes. Never read text from events.
        // Tool requests use the captured text. Editing still verifies the live editor.
        val windowChanged = event?.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (windowChanged) windowEpoch.value++
        if (bubble == null) refreshBubble()
        else if (windowChanged) {
            scheduleGeometryUpdate()
            if (draggingBubble) {
                waitForCaptureHold()
            }
        }
        val focusChanged = event?.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
            event?.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED
        if (bubble != null && !touchingBubble && !draggingBubble && (windowChanged || focusChanged)) {
            handler.removeCallbacks(checkEditorFocus)
            handler.postDelayed(checkEditorFocus, 70)
        }
    }

    override fun onInterrupt() {
        hideLensChat()
        cancelOcr()
        gradualWork?.cancel()
        val wasDragging = draggingBubble
        endDrag()
        if (wasDragging) {
            val frame = screen()
            if (dragFrame == frame) snapToEdge(dragX, dragY, frame = frame) else styleBubble(screenFrame = frame)
        }
        closeInline()
        closePanel()
    }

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
        lensInputReceiver = null
        if (connected) {
            connected = false
            languageObserver?.cancel()
            languageObserver = null
            appearanceObserver?.cancel()
            appearanceObserver = null
            prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            contentResolver.unregisterContentObserver(chatMotionObserver)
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
        val tabWidth = dockedHandleWidth(frame)
        val params = windowParams(tabWidth, size)
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        params.x = if (right) (frame.right - tabWidth).coerceAtLeast(frame.left) else frame.left
        params.y = dockY(frame, size)
        val view = ChatHandle().apply {
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            elevation = dp(7).toFloat()
            setOnApplyWindowInsetsListener { _, insets ->
                if (legacyInsets != insets) {
                    legacyInsets = insets
                    scheduleGeometryUpdate()
                }
                insets
            }
            setOnClickListener {
                val preview = inlineView as? InlineResultView
                when {
                    chatCard != null -> hideLensChat()
                    preview?.showsSource == true -> openPanel(inlineSource)
                    inlineView != null -> closeInline()
                    panel == null -> toggleOrbit()
                    else -> closePanel()
                }
            }
            setOnLongClickListener {
                if (locked || bubble == null) false
                else {
                    hideLensChat()
                    toggleOrbit()
                    true
                }
            }
            setOnTouchListener(makeDragListener())
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return
        bubble = view
        bubbleParams = params
        lastFrame = frame
        view.requestApplyInsets()
        styleBubble()
        chatIndicatorObserver?.cancel()
        chatIndicatorObserver = scope.launch {
            app.chatWorkspace.state.map { state ->
                state.windows[app.chatWorkspace.lensWindowId]?.let { it.busy to it.lensUnread }
            }.distinctUntilChanged().collect {
                chatBadge = it ?: (false to false)
                updateChatIndicator()
            }
        }
    }

    private fun styleBubble(
        screenFrame: Rect? = null, dock: Rect? = null
    ) {
        val view = bubble ?: return
        val params = bubbleParams ?: return
        if (dockAnimation != null) return
        val opacity = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100)
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        view.text = ""
        updateLensLabel()
        if (draggingBubble) {
            dragLens?.alpha = opacity / 100f
            return
        }
        val frame = screenFrame ?: screen()
        val width = dock?.width() ?: dockedHandleWidth(frame)
        val size = dock?.height() ?: fitBubbleSize(dp(BubblePreferences.size(prefs)), frame)
        val rounded = dp(DOCKED_HANDLE_CORNER_DP).toFloat()
        val left = if (right) rounded else 0f
        val outerRight = if (!right) rounded else 0f
        val inset = (width - dp(DOCKED_HANDLE_WIDTH_DP)).coerceAtLeast(0)
        view.background = InsetDrawable(GradientDrawable().apply {
            setColor(prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor))
            cornerRadii = floatArrayOf(left, left, outerRight, outerRight, outerRight, outerRight, left, left)
        }, if (right) inset else 0, 0, if (right) 0 else inset, 0)
        view.alpha = opacity / 100f
        val x = dock?.left ?: if (right) frame.right - width else frame.left
        val y = dock?.top ?: dockY(frame, size)
        val geometryChanged = params.width != width || params.height != size || frame != lastFrame
        val restoreTouch = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE != 0
        if (geometryChanged || params.x != x || params.y != y || restoreTouch || params.alpha != 1f) {
            params.alpha = 1f
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            lastFrame = frame
            params.width = width
            params.height = size
            move(params, x, y, frame)
        }
        removeDragLens()
        updateChatIndicator()
    }

    private fun showDragLens(startY: Int): Boolean {
        val handle = bubble ?: return false
        val handleParams = bubbleParams ?: return false
        val frame = screen()
        val params = windowParams(frame.width().coerceAtLeast(1), frame.height().coerceAtLeast(1)).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            x = frame.left
            y = frame.top
        }
        val lens = DragLensView(this).apply {
            alpha = handle.alpha
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        if (runCatching { wm.addView(lens, params) }.isFailure) return false
        // Leave the touch window at its original bounds. Only the lens owns the large surface.
        handleParams.alpha = 0f
        if (runCatching { wm.updateViewLayout(handle, handleParams) }.isFailure) {
            handleParams.alpha = 1f
            runCatching { wm.removeViewImmediate(lens) }
            return false
        }
        dragLens = lens
        dragFrame = frame
        dragLensSize = fitBubbleSize(dp(DRAG_LENS_SIZE_DP), frame)
        dragLensAbove = startY - dp(18) - dragLensSize >= frame.top
        state = OverlayState.DRAG_LENS
        updateLensLabel()
        return true
    }

    private fun removeDragLens() {
        val lens = dragLens ?: return
        dragLens = null
        dragFrame = null
        handler.removeCallbacks(updateDragPreview)
        runCatching { wm.removeViewImmediate(lens) }
    }

    private fun dockY(frame: Rect, height: Int): Int {
        val stableFrame = screenWithoutKeyboard()
        val stableHeight = fitBubbleSize(dp(BubblePreferences.size(prefs)), stableFrame)
        val anchorY = bubbleDockY(stableFrame, stableHeight, prefs.getFloat(BubblePreferences.POSITION, .44f))
        return anchorY.coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
    }

    private fun dockedHandleWidth(frame: Rect): Int =
        minOf(dp(DOCKED_TOUCH_WIDTH_DP), frame.width().coerceAtLeast(1))

    private fun makeDragListener(): View.OnTouchListener {
        var downX = 0f
        var downY = 0f
        var holdX = 0f
        var holdY = 0f
        var needsHold = true
        // Small finger movements while holding should not turn a long press into a drag.
        val touchSlop = maxOf(ViewConfiguration.get(this).scaledTouchSlop.toFloat(), dp(12).toFloat())
        return View.OnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    releaseChatFocus()
                    cancelOcr()
                    dockAnimation?.end()
                    stopEditorFocusPulse()
                    downX = event.rawX
                    downY = event.rawY
                    needsHold = true
                    dragMode = BubbleDragMode.LENS
                    activeDragPointer = event.getPointerId(0)
                    v.isPressed = true
                    handler.removeCallbacks(openLensModesOnHold)
                    handler.postDelayed(openLensModesOnHold, ViewConfiguration.getLongPressTimeout().toLong())
                    // Only this small floating pointer requests unbatched touch delivery.
                    v.requestUnbufferedDispatch(event)
                }
                MotionEvent.ACTION_MOVE -> if (event.getPointerId(0) == activeDragPointer) {
                    val distance = kotlin.math.hypot(event.rawX - downX, event.rawY - downY)
                    if (!draggingBubble && distance > touchSlop) {
                        handler.removeCallbacks(openLensModesOnHold)
                        hideLensChat()
                        updateChatIndicator(allowPulse = false)
                        closeInline()
                        closePanel()
                        handler.removeCallbacks(updateGeometry)
                        handler.removeCallbacks(checkEditorFocus)
                        bubbleParams?.let { params ->
                            val barWidth = minOf(params.width, dp(DOCKED_HANDLE_WIDTH_DP))
                            val barInset = if (prefs.getBoolean(BubblePreferences.RIGHT, true)) params.width - barWidth else 0
                            dragOffsetX = params.x + barInset + barWidth / 2f - downX
                            dragOffsetY = params.y + params.height / 2f - downY
                        }
                        dragProgress = if (animationsAllowed()) 0f else 1f
                        if (!showDragLens(event.rawY.toInt())) endDrag()
                    }
                    if (draggingBubble) {
                        val progress = ((distance - touchSlop) / dp(24).coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragProgress = maxOf(dragProgress, progress)
                        placeDraggedHandle(event.rawX.toInt(), event.rawY.toInt())
                        if (needsHold || kotlin.math.hypot(event.rawX - holdX, event.rawY - holdY) > dp(6)) {
                            holdX = event.rawX
                            holdY = event.rawY
                            needsHold = false
                            waitForCaptureHold()
                        }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val isActivePointer = event.getPointerId(0) == activeDragPointer
                    val wasDragging = draggingBubble
                    val releaseFrame = if (wasDragging) screen() else null
                    val validDrop = isActivePointer && releaseFrame != null && dragFrame == releaseFrame
                    // Capture and dock from the lens position the user saw before lifting.
                    val dropX = dragX
                    val dropY = dragY
                    val shouldCapture = captureReady
                    endDrag()
                    if (validDrop) {
                        val captured = shouldCapture && inspectDrop(dropX, dropY)
                        snapToEdge(dropX, dropY, captured, frame = releaseFrame)
                    } else if (wasDragging) {
                        styleBubble(screenFrame = releaseFrame)
                    } else if (isActivePointer) {
                        v.performClick()
                    }
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                    val wasDragging = draggingBubble
                    endDrag()
                    // Cancellation may lack valid event coordinates; use the last displayed handle center.
                    if (wasDragging) {
                        val frame = screen()
                        if (dragFrame == frame) snapToEdge(dragX, dragY, frame = frame)
                        else styleBubble(screenFrame = frame)
                    }
                }
            }
            true
        }
    }

    private fun placeDraggedHandle(x: Int, y: Int) {
        val frame = dragFrame ?: return
        val view = dragLens ?: return
        val size = dragLensSize
        val gap = dp(18)
        val progress = dragProgress * dragProgress * (3f - 2f * dragProgress)
        val normalOffsetY = if (dragLensAbove) -gap - size / 2f else gap + size / 2f
        val centerX = x + dragOffsetX * (1f - progress)
        val centerY = y + dragOffsetY * (1f - progress) + normalOffsetY * progress
        val top = (centerY - size / 2).toInt()
        val left = (centerX - size / 2).toInt().coerceIn(frame.left, (frame.right - size).coerceAtLeast(frame.left))
        val clampedTop = top.coerceIn(frame.top, (frame.bottom - size).coerceAtLeast(frame.top))
        dragX = left + size / 2
        dragY = clampedTop + size / 2
        view.fingerY = (y - frame.top).toFloat()
        view.placeLens(dragX - frame.left, dragY - frame.top, size)
    }

    private fun updateLensLabel() {
        val view = bubble ?: return
        val blocked = dragMode == BubbleDragMode.BLOCKED
        dragLens?.apply {
            lensColor = prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor)
            lensBlocked = blocked
        }
        val label = if (draggingBubble) {
            if (blocked) wording("عدسة النص: حقل محمي", "Text lens: protected field")
            else wording("عدسة النص", "Text lens")
        } else when {
            chatBadge.first -> wording("أدوات الكتابة، رد الدردشة جارٍ", "Writing tools, chat reply in progress")
            chatBadge.second -> wording("أدوات الكتابة، رد دردشة جديد", "Writing tools, new chat reply")
            prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false) ->
                wording("العدسة، الترجمة التلقائية مفعّلة", "Lens, automatic translation is on")
            else -> wording("أدوات الكتابة بالذكاء الاصطناعي", "AI writing tools")
        }
        if (view.contentDescription != label) view.contentDescription = label
    }

    /** Draw the magnifier independently of the font selected by the user. */
    private class DragLensView(context: Context) : View(context) {
        private val emblem = BitmapFactory.decodeResource(resources, com.example.R.drawable.bubble_emblem)
        private val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val emblemBounds = RectF()
        private val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private var glass: RadialGradient? = null
        private var lensX = 0
        private var lensY = 0
        private var lensSize = 0
        var fingerY = 0f
            set(value) {
                if (field == value) return
                field = value
                if (previewText != null) invalidate()
            }
        private val previewPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f * resources.displayMetrics.scaledDensity
        }
        private val previewBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF01A2233.toInt() }
        private var previewLayout: StaticLayout? = null
        var previewText: String? = null
            set(value) {
                if (field == value) return
                field = value
                previewLayout = null
                invalidate()
            }

        var settleScale = 1f
            set(value) { field = value; invalidate() }

        var captureReady = false
            set(value) {
                if (field != value) { field = value; invalidate() }
            }

        fun placeLens(x: Int, y: Int, size: Int) {
            if (lensX == x && lensY == y && lensSize == size) return
            lensX = x
            lensY = y
            if (lensSize != size) {
                lensSize = size
                val radius = size * .30f
                emblemBounds.set(-radius, -radius, radius, radius)
                glass = if (radius > 0) RadialGradient(-radius * .35f, -radius * .48f,
                    radius * 1.65f, intArrayOf(0xCC91ADB8.toInt(), 0xE6263941.toInt(), 0xF20B1419.toInt()),
                    floatArrayOf(0f, .52f, 1f), Shader.TileMode.CLAMP) else null
            }
            invalidate()
        }

        var lensBlocked = false
            set(value) { field = value; invalidate() }
        var lensColor = Color.WHITE
            set(value) { field = value; invalidate() }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val size = lensSize.toFloat()
            if (size <= 0f) return
            val saved = canvas.save()
            canvas.translate(lensX.toFloat(), lensY.toFloat())
            canvas.scale(settleScale, settleScale)
            val cx = 0f
            val cy = 0f
            val radius = size * .30f

            // The rim and handle follow the chosen bubble color.
            lensPaint.shader = null
            lensPaint.style = Paint.Style.STROKE
            lensPaint.strokeWidth = size * .14f
            lensPaint.color = ColorUtils.blendARGB(lensColor, Color.BLACK, .20f)
            canvas.drawLine(cx + radius * .68f, cy + radius * .68f,
                cx + size * .36f, cy + size * .36f, lensPaint)
            lensPaint.strokeWidth = size * .09f
            lensPaint.color = lensColor
            canvas.drawLine(cx + radius * .68f, cy + radius * .68f,
                cx + size * .36f, cy + size * .36f, lensPaint)

            // A translucent dark lens with a soft highlight, inside the colored rim.
            lensPaint.style = Paint.Style.FILL
            lensPaint.shader = glass
            canvas.drawCircle(cx, cy, radius, lensPaint)
            emblem?.let { canvas.drawBitmap(it, null, emblemBounds, emblemPaint) }
            lensPaint.shader = null
            lensPaint.style = Paint.Style.STROKE
            lensPaint.strokeWidth = size * .075f
            lensPaint.color = ColorUtils.blendARGB(lensColor, Color.BLACK, .30f)
            canvas.drawCircle(cx, cy, radius, lensPaint)
            lensPaint.strokeWidth = size * .04f
            lensPaint.color = ColorUtils.blendARGB(lensColor, Color.WHITE, .22f)
            canvas.drawCircle(cx, cy, radius, lensPaint)
            lensPaint.strokeWidth = size * .016f
            lensPaint.color = ColorUtils.blendARGB(lensColor, Color.WHITE, .72f)
            canvas.drawCircle(cx, cy, radius - size * .045f, lensPaint)

            if (captureReady && !lensBlocked) {
                lensPaint.strokeWidth = size * .055f
                lensPaint.color = Color.WHITE
                canvas.drawCircle(cx, cy, radius + size * .08f, lensPaint)
            }
            if (lensBlocked) {
                lensPaint.strokeWidth = size * .055f
                lensPaint.color = Color.WHITE
                canvas.drawLine(cx - radius * .65f, cy + radius * .65f,
                    cx + radius * .65f, cy - radius * .65f, lensPaint)
            }
            canvas.restoreToCount(saved)
            drawPreview(canvas)
        }

        private fun drawPreview(canvas: Canvas) {
            val text = previewText ?: return
            val density = resources.displayMetrics.density
            val padding = 8f * density
            val gap = 4f * density
            val maxTextWidth = (minOf(width.toFloat(), 220f * density) - padding * 2).toInt()
            if (maxTextWidth <= 0) return
            val layout = previewLayout?.takeIf { it.width <= maxTextWidth } ?: run {
                val textWidth = kotlin.math.ceil(previewPaint.measureText(text)).toInt().coerceIn(1, maxTextWidth)
                StaticLayout.Builder.obtain(text, 0, text.length, previewPaint, textWidth)
                    .setMaxLines(1)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build().also { previewLayout = it }
            }
            val chipWidth = layout.width + 2 * padding
            val chipHeight = layout.height + 2 * gap
            if (chipHeight > height) return
            val x = (lensX - chipWidth / 2).coerceIn(0f, (width - chipWidth).coerceAtLeast(0f))
            val y = bubbleLensPreviewTop(lensY.toFloat(), lensSize / 2f, fingerY, chipHeight,
                height.toFloat(), gap, 40f * density)
            canvas.drawRoundRect(x, y, x + chipWidth, y + chipHeight, padding, padding, previewBackground)
            val saved = canvas.save()
            canvas.translate(x + padding, y + gap)
            layout.draw(canvas)
            canvas.restoreToCount(saved)
        }
    }

    private fun endDrag() {
        handler.removeCallbacks(openLensModesOnHold)
        activeDragPointer = MotionEvent.INVALID_POINTER_ID
        bubble?.isPressed = false
        stopDragAnalysis()
        if (draggingBubble) state = OverlayState.DOCKED
    }

    private fun snapToEdge(centerX: Int, centerY: Int, captured: Boolean = false, frame: Rect = screen()) {
        val view = dragLens ?: return
        val origin = dragFrame ?: return
        val handle = bubble ?: return
        val params = bubbleParams ?: return
        if (dockAnimation != null) return
        val width = dockedHandleWidth(frame)
        val height = fitBubbleSize(dp(BubblePreferences.size(prefs)), frame)
        val snap = bubbleSnap(frame, width, height, centerX, centerY)
        // Save in the system-bar frame, never as a fraction of the keyboard's temporary height.
        val stableFrame = screenWithoutKeyboard()
        val stableHeight = fitBubbleSize(dp(BubblePreferences.size(prefs)), stableFrame)
        val travel = (stableFrame.height() - stableHeight).coerceAtLeast(1)
        savingDock = true
        try {
            prefs.edit().putBoolean(BubblePreferences.RIGHT, snap.right)
                .putFloat(BubblePreferences.POSITION, (snap.y - stableFrame.top).toFloat() / travel).apply()
        } finally {
            savingDock = false
        }
        val dock = Rect(snap.targetX, snap.y, snap.targetX + width, snap.y + height)
        if (!animationsAllowed()) {
            styleBubble(screenFrame = frame, dock = dock)
            return
        }

        // Animate the drawing inside the drag window. Let touches reach the underlying
        // app while the full-size window settles, then restore the narrow touch target.
        val barWidth = minOf(width, dp(DOCKED_HANDLE_WIDTH_DP))
        val targetX = snap.targetX + (if (snap.right) width - barWidth else 0) + barWidth / 2
        val targetY = snap.y + height / 2
        val originX = origin.left
        val originY = origin.top
        val lensSize = dragLensSize
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (captured) 220 else 140
            addUpdateListener {
                val fraction = it.animatedFraction
                val x = centerX + ((targetX - centerX) * fraction).toInt()
                val y = centerY + ((targetY - centerY) * fraction).toInt()
                view.settleScale = 1f - fraction * (1f - (barWidth.toFloat() / lensSize).coerceAtMost(1f))
                view.placeLens(x - originX, y - originY, lensSize)
            }
            doOnEnd {
                if (dockAnimation === it) {
                    dockAnimation = null
                    val currentFrame = screen()
                    // Commit one layout. If the available area changed, clamp the saved
                    // screen anchor rather than applying the old target and then moving it.
                    styleBubble(screenFrame = currentFrame, dock = dock.takeIf { currentFrame == frame })
                    updatePanelGeometry(currentFrame)
                }
            }
        }
        dockAnimation = animator
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        runCatching { wm.updateViewLayout(handle, params) }
        animator.start()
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

    private fun restoreBubbleOpacity() {
        bubble?.alpha = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100) / 100f
    }

    private fun stopDragAnalysis() {
        handler.removeCallbacks(updateDragPreview)
        captureReady = false
        dragLens?.captureReady = false
        dragLens?.previewText = null
        lastLensDiagnostic = null
        restoreBubbleOpacity()
    }

    private fun scheduleGeometryUpdate() {
        handler.removeCallbacks(updateGeometry)
        handler.post(updateGeometry)
    }

    private fun move(params: WindowManager.LayoutParams, x: Int, y: Int, frame: Rect = screen()) {
        params.x = x.coerceIn(frame.left, (frame.right - params.width).coerceAtLeast(frame.left))
        params.y = y.coerceIn(frame.top, (frame.bottom - params.height).coerceAtLeast(frame.top))
        bubble?.let { runCatching { wm.updateViewLayout(it, params) } }
    }

    private fun targetAt(x: Int, y: Int): BubbleWindowTarget? {
        if (!connected || locked || !prefs.getBoolean(BubblePreferences.ENABLED, false)) return null
        return bubbleWindowAt(windows, x, y)
    }

    private fun inspectDrop(x: Int, y: Int): Boolean {
        val target = runCatching { targetAt(x, y) }.getOrNull()
        val hit = runCatching { target?.root?.bubbleHitAt(x, y) }.getOrNull()
        val picked = (hit as? BubbleHit.Text)?.capture
        if (com.example.BuildConfig.DEBUG) android.util.Log.d("BayanA11y", "drop captured=${picked != null}")
        val visualBounds = when (hit) {
            is BubbleHit.Visual -> hit.bounds
            is BubbleHit.Text -> hit.visualBounds
            else -> null
        }
        if (target != null && ocrPreferences.enabled &&
            (hit == BubbleHit.Empty || visualBounds != null)) {
            if (scanDroppedArea(target, x, y, visualBounds, picked)) return false
        }
        if (picked != null) return showLensCapture(picked, x, y)
        if (ocrPreferences.enabled && (hit == BubbleHit.Empty || visualBounds != null)) return false
        notifyUser(wording("لا يوجد نص قابل للقراءة هنا.", "No readable text here."))
        return false
    }

    private fun showLensCapture(capture: BubbleCapture, x: Int, y: Int): Boolean {
        // An input field uses the normal preview and tools for this capture only.
        if (!capture.fromEditor && prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false)) {
            this.capture = capture
            runTool(action = BuiltinBotAction.TRANSLATE, automaticTranslation = true)
            if (inlineSource !== capture) return false
        } else if (!showInline(capture)) {
            notifyUser(wording("تعذّر عرض النص الملتقط.", "Could not display the captured text."))
            return false
        }
        showCaptureFlash(x, y)
        return true
    }

    private fun cancelOcr() {
        ocrWork?.cancel()
        ocrWork = null
    }

    private fun ocrAreaUncovered(target: BubbleWindowTarget, area: Rect): Boolean =
        windows.none { window ->
            window.layer > target.layer && window.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY &&
                Rect.intersects(area, Rect().also(window::getBoundsInScreen))
        }

    private fun scanDroppedArea(target: BubbleWindowTarget, x: Int, y: Int,
        visualBounds: Rect?, fallback: BubbleCapture?): Boolean {
        if (!hasTrustedOcrEngine()) {
            if (fallback == null) notifyUser(wording("ثبّت ملحق OCR الموقّع بالمفتاح نفسه من إعدادات الماسح.", "Install the OCR add-on signed with the same key from scanner settings."))
            return false
        }
        val primary = ocrPreferences.preferredModel()
        val secondary = ocrPreferences.secondaryModel()
        if (secondary != null && !supportsOcrLines()) {
            notifyUser(wording("حدّث ملحق OCR للمسح بلغتين.", "Update the OCR add-on to scan in two languages."))
            return false
        }
        val models = listOfNotNull(primary, secondary).map { model ->
            val directory = app.ocrModels.modelDirectory(model)
            if (directory == null) {
                if (fallback == null) notifyUser(wording("نزّل نماذج اللغات المختارة من إعدادات OCR.", "Download the selected language models in OCR settings."))
                return false
            }
            model to directory
        }
        val owner = target.root.packageName?.toString() ?: return false
        val area = Rect(x - dp(180), y - dp(80), x + dp(180), y + dp(80))
        if ((visualBounds != null && !area.intersect(visualBounds)) ||
            !area.intersect(target.bounds) || !area.intersect(screen()) || !runCatching {
                ocrAreaUncovered(target, area) && target.root.allowsOcrIn(area)
            }.getOrDefault(false)) {
            if (fallback == null) notifyUser(wording("لا يمكن مسح هذه المنطقة.", "This area cannot be scanned."))
            return false
        }
        cancelOcr()
        val scanFrame = screen()
        val searchIndicator = showCaptureFlash(x, y, searching = true)
        ocrWork = scope.launch {
            try {
            fun currentTarget(): BubbleWindowTarget? {
                val candidate = runCatching { targetAt(x, y) }.getOrNull() ?: return null
                return candidate.takeIf {
                    it.id == target.id && it.bounds == target.bounds && screen() == scanFrame &&
                        it.root.packageName?.toString() == owner && ocrPreferences.enabled &&
                        runCatching { ocrAreaUncovered(it, area) && it.root.allowsOcrIn(area) }.getOrDefault(false)
                }
            }
            val image = if (Build.VERSION.SDK_INT >= 34) {
                captureOcrArea(target.id, target.bounds, area)
            } else {
                val session = requestLegacyCapture(this@AiBubbleService)
                if (session == null) {
                    val current = currentTarget()
                    val existing = (current?.root?.bubbleHitAt(x, y) as? BubbleHit.Text)?.capture
                    if (existing != null) showLensCapture(existing, x, y)
                    else notifyUser(wording("لم يُسمح بالتقاط الصورة.", "Screen capture was not allowed."))
                    return@launch
                }
                try {
                    // Wait for the system consent activity to leave, and never capture a different target.
                    val restored = withTimeoutOrNull(5_000) { windowEpoch.first { currentTarget() != null } }
                    if (restored == null || currentTarget() == null) null else {
                        searchIndicator?.visibility = View.INVISIBLE
                        try { session.capture(area) } finally { searchIndicator?.visibility = View.VISIBLE }
                    }
                } finally {
                    session.stopSelf()
                }
            }
            val optical = if (image == null) null else try {
                withContext(Dispatchers.Default) {
                    ocrMutex.withLock { recognizeOcrArea(this@AiBubbleService, image, area, models) }
                }
            } finally {
                image.recycle()
            }
            val current = runCatching { targetAt(x, y) }.getOrNull() ?: return@launch
            if (current.id != target.id || current.bounds != target.bounds || screen() != scanFrame ||
                current.root.packageName?.toString() != owner || !ocrPreferences.enabled ||
                !runCatching { ocrAreaUncovered(current, area) && current.root.allowsOcrIn(area) }.getOrDefault(false)) return@launch
            val accessible = runCatching { current.root.lensTextIn(area) }.getOrDefault(emptyList())
            val blocks = mergeLensText(accessible, optical.orEmpty())
            if (blocks.isEmpty()) {
                val currentText = (runCatching { current.root.bubbleHitAt(x, y) }.getOrNull() as? BubbleHit.Text)?.capture
                if (currentText != null) showLensCapture(currentText, x, y)
                else notifyUser(wording("لم يجد الماسح نصًا متاحًا.", "The scanner found no available text."))
            } else {
                val value = blocks.joinToString("\n") { it.text }.take(MAX_BUBBLE_TEXT)
                showLensCapture(BubbleCapture(current.id, owner, value, null, blocks = blocks), x, y)
            }
            } finally {
                if (searchIndicator != null && captureFlash === searchIndicator) clearCaptureFlash()
            }
        }
        return true
    }

    private fun focusedApplication(): AccessibilityWindowInfo? = windows.firstOrNull {
        it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused
    }

    private fun root(diagnostics: AccessibilityReadDiagnostics? = null): AccessibilityNodeInfo? {
        if (locked || !prefs.getBoolean(BubblePreferences.ENABLED, false)) {
            diagnostics?.count(if (locked) AccessibilityReadDiagnostics.Reason.LOCKED
                else AccessibilityReadDiagnostics.Reason.DISABLED)
            return null
        }
        // Avoid reading through a focused system dialog or a secure input window.
        if (windows.any { it.isFocused && it.type != AccessibilityWindowInfo.TYPE_APPLICATION &&
                it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }) {
            diagnostics?.count(AccessibilityReadDiagnostics.Reason.NON_APP_WINDOW)
            return null
        }
        val window = focusedApplication() ?: run {
            diagnostics?.count(AccessibilityReadDiagnostics.Reason.NO_FOCUSED_APP)
            return null
        }
        val root = window.root ?: run {
            diagnostics?.count(AccessibilityReadDiagnostics.Reason.ROOT_UNAVAILABLE)
            return null
        }
        val pkg = root.packageName?.toString()
        if (pkg == null || pkg == "android" || pkg == "com.android.settings" ||
            pkg == "com.android.systemui" || pkg.endsWith(".permissioncontroller") ||
            pkg.endsWith(".packageinstaller")) {
            diagnostics?.count(if (pkg == null) AccessibilityReadDiagnostics.Reason.OWNER_UNAVAILABLE
                else AccessibilityReadDiagnostics.Reason.EXCLUDED_APP)
            root.releaseNode()
            return null
        }
        if (diagnostics != null) {
            diagnostics.targetPackage = pkg
            diagnostics.targetName = runCatching {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString()
            }.getOrNull()
        }
        return root
    }

    private inline fun read(block: (AccessibilityNodeInfo) -> BubbleCapture?): BubbleCapture? =
        runCatching { root()?.let(block) }.getOrNull()

    private fun removeBubble() {
        hideLensChat()
        chatIndicatorObserver?.cancel()
        chatIndicatorObserver = null
        chatPulse?.cancel()
        chatPulse = null
        cancelOcr()
        gradualWork?.cancel()
        undoLastApply = null
        val animation = dockAnimation
        dockAnimation = null
        animation?.cancel()
        handler.removeCallbacks(checkEditorFocus)
        insideEditor = false
        stopEditorFocusPulse()
        endDrag()
        removeDragLens()
        closeInline()
        closePanel()
        bubble?.let { runCatching { wm.removeViewImmediate(it) } }
        bubble = null
        bubbleParams = null
        lastFrame = null
        legacyInsets = null
        handler.removeCallbacks(updateGeometry)
    }

    private fun lensActionTint(icon: Int, darkCard: Boolean, fallback: Int): Int {
        if (!prefs.getBoolean(BubblePreferences.COLORED_CARD_ICONS, false)) return fallback
        return when (icon) {
            com.example.R.drawable.ic_archive_copy -> if (darkCard) 0xFF90CAFF else 0xFF125496
            com.example.R.drawable.ic_archive_translate -> if (darkCard) 0xFF6DE5ED else 0xFF006572
            com.example.R.drawable.ic_archive_grammar -> if (darkCard) 0xFFF8CB78 else 0xFF805000
            com.example.R.drawable.ic_bot_group -> if (darkCard) 0xFFF7AEE1 else 0xFF8C286B
            com.example.R.drawable.ic_bubble_apply -> if (darkCard) 0xFF82E7A6 else 0xFF14673D
            com.example.R.drawable.ic_output_refresh -> if (darkCard) 0xFFFFB09A else 0xFF973F27
            com.example.R.drawable.ic_bubble_gradual -> if (darkCard) 0xFFD5BDFF else 0xFF654197
            else -> return fallback
        }.toInt()
    }

    private fun centeredLensActions(actions: LinearLayout) = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        isFillViewport = true
        actions.gravity = Gravity.CENTER
        addView(actions, FrameLayout.LayoutParams(-2, -1))
    }

    private fun lensCardDivider() = View(this).apply {
        tag = "lens_card_divider"
        setBackgroundColor(0xFF4285F4.toInt())
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun showInline(source: BubbleCapture, toolLoading: Boolean = false): Boolean {
        closeInline()
        val frame = screen()
        val target = source.boundsInScreen
        val width = target.width().coerceAtLeast(dp(240))
            .coerceAtMost(frame.width().coerceAtLeast(1))
        val availableHeight = frame.height().coerceAtLeast(1)
        val actionSize = if (toolLoading) 0 else minOf(dp(48), width / 3, availableHeight / 2)
        val dividerHeight = if (toolLoading) 0 else minOf(dp(1).coerceAtLeast(1), availableHeight - actionSize)
        var previewActions: LinearLayout? = null
        val view = InlineResultView(this, showsSource = !toolLoading).apply preview@ {
            bindAppearance { background = shape(cardColor, 14) }
            clipToOutline = true
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            sourceText.apply {
                bindAppearance { setTextColor(this@AiBubbleService.textColor) }
                setPadding(dp(10), dp(6), dp(10), dp(6))
                gravity = Gravity.CENTER
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                maxLines = if (toolLoading) 5 else 4
                ellipsize = TextUtils.TruncateAt.END
                text = if (toolLoading) wording("جارٍ التحميل… ✕", "Loading… ✕") + "\n" + source.text
                    else source.text
                if (!toolLoading) {
                    enableTextSelection(this, source.packageName, focusOnLongPress = true)
                    enableWebLinks(this)
                    setOnClickListener { if (inlineView === this@preview) openPanel(source) }
                }
                measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(availableHeight - actionSize - dividerHeight, View.MeasureSpec.AT_MOST))
            }
            addView(sourceText, FrameLayout.LayoutParams(-1, -1).apply {
                bottomMargin = actionSize + dividerHeight
            })
            if (!toolLoading) {
                val actions = LinearLayout(this@AiBubbleService).apply {
                    gravity = Gravity.CENTER
                    fun addAction(icon: Int, description: String, onClick: () -> Unit) {
                        addView(ImageButton(this@AiBubbleService).apply {
                            setImageResource(icon)
                            bindAppearance { setColorFilter(lensActionTint(icon, dark, this@AiBubbleService.textColor)) }
                            setBackgroundColor(Color.TRANSPARENT)
                            val padding = minOf(dp(12), actionSize / 4)
                            setPadding(padding, padding, padding, padding)
                            contentDescription = description
                            setOnClickListener { if (inlineView === this@preview) onClick() }
                        }, LinearLayout.LayoutParams(actionSize, actionSize))
                    }
                    addAction(com.example.R.drawable.ic_archive_copy, wording("نسخ النص الأصلي", "Copy original text")) {
                        if (copy(source.text, source.packageName, original = true)) closeInline()
                    }
                    addAction(R.drawable.ic_toolbar_edit_text_mode, wording("تحديد النص", "Select text")) {
                        beginTextSelection(sourceText)
                    }
                    addAction(com.example.R.drawable.ic_archive_translate, wording("ترجمة النص", "Translate text")) {
                        translateInline(source)
                    }
                    addAction(com.example.R.drawable.ic_archive_grammar, wording("تصحيح القواعد", "Correct grammar")) {
                        capture = source
                        runTool(action = BuiltinBotAction.GRAMMAR)
                    }
                    addAction(android.R.drawable.ic_dialog_email, wording("دردشة عن النص", "Chat about this text")) {
                        showLensChat(source.text)
                    }
                }
                previewActions = actions
                val actionScroll = centeredLensActions(actions)
                addView(actionScroll, FrameLayout.LayoutParams(-1, actionSize, Gravity.BOTTOM))
                val selectionActions = textSelectionActions(sourceText, source.packageName)
                addView(selectionActions, FrameLayout.LayoutParams(-1, actionSize, Gravity.BOTTOM))
                addView(lensCardDivider(), FrameLayout.LayoutParams(-1, dividerHeight, Gravity.BOTTOM).apply {
                    bottomMargin = actionSize
                })
                sourceText.onSelectionChanged = { selected ->
                    actionScroll.visibility = if (selected) View.GONE else View.VISIBLE
                    selectionActions.visibility = if (selected) View.VISIBLE else View.GONE
                }
            }
            contentDescription = if (toolLoading) wording("جارٍ تجهيز النتيجة، اضغط للإلغاء", "Preparing the result, tap to cancel")
                else wording("فتح أدوات الكتابة", "Open writing tools")
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    if ((layoutParams as? WindowManager.LayoutParams)?.flags?.and(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0) closeInline()
                    true
                } else false
            }
            setOnClickListener {
                if (toolLoading) closeInline()
                else if (inlineView === this) openPanel(source)
            }
        }
        val height = (view.sourceText.measuredHeight + actionSize + dividerHeight)
            .coerceIn(minOf(availableHeight, dp(36) + actionSize), availableHeight)
        val params = windowParams(width, height).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            x = target.left.coerceIn(frame.left, (frame.right - width).coerceAtLeast(frame.left))
            y = target.top.coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return false
        inlineView = view
        inlineSource = source
        state = if (toolLoading) OverlayState.LOADING_INLINE else OverlayState.RESULT_INLINE
        val botActions = previewActions
        if (botActions != null && !prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).isNullOrEmpty()) {
            inlineBotWork = scope.launch {
                val bots = loadPreviewBots()
                if (inlineView !== view) return@launch
                val selected = prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).orEmpty()
                bots.filter { it.id.toString() in selected }.forEach { bot ->
                    botActions.addView(LinearLayout(this@AiBubbleService).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        contentDescription = wording("تشغيل البوت: ${bot.name}", "Run bot: ${bot.name}")
                        isClickable = true
                        isFocusable = true
                        addView(ImageView(this@AiBubbleService).apply {
                            setImageResource(com.example.R.drawable.ic_bot_group)
                            bindAppearance { setColorFilter(lensActionTint(com.example.R.drawable.ic_bot_group, dark, this@AiBubbleService.textColor)) }
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }, LinearLayout.LayoutParams(actionSize / 2, actionSize / 2))
                        addView(TextView(this@AiBubbleService).apply {
                            text = bot.name
                            bindAppearance { setTextColor(this@AiBubbleService.textColor) }
                            textSize = 9f
                            gravity = Gravity.CENTER
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }, LinearLayout.LayoutParams(actionSize, -2))
                        setOnClickListener {
                            if (inlineView !== view) return@setOnClickListener
                            inlineBotWork?.cancel()
                            inlineBotWork = scope.launch {
                                val current = loadPreviewBots().firstOrNull { it.id == bot.id }
                                if (inlineView !== view || current == null ||
                                    current.id.toString() !in prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).orEmpty()
                                ) return@launch
                                inlineBotWork = null
                                capture = source
                                runTool(bot = current)
                            }
                        }
                    }, LinearLayout.LayoutParams(actionSize, actionSize))
                }
            }
        }
        handler.postDelayed(expireInline, 120_000)
        if (toolLoading && animationsAllowed()) {
            shimmer = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 360
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener { view.sourceText.shimmerPosition = it.animatedValue as Float }
                start()
            }
        }
        return true
    }

    private fun closeInline() {
        inlineBotWork?.cancel()
        inlineBotWork = null
        handler.removeCallbacks(expireInline)
        request?.cancel()
        request = null
        toolWork?.cancel()
        toolWork = null
        clearCaptureFlash()
        shimmer?.cancel()
        shimmer = null
        inlineView?.let { runCatching { wm.removeViewImmediate(it) } }
        inlineView = null
        inlineSource = null
        if (state == OverlayState.LOADING_INLINE || state == OverlayState.RESULT_INLINE) state = OverlayState.DOCKED
    }

    private fun showCaptureFlash(x: Int, y: Int, searching: Boolean = false): View? {
        clearCaptureFlash()
        val size = dragLensSize
        if (size <= 0) return null
        // This small window sits above the result card. Its brief, static outline also
        // works when system animations are disabled and never intercepts a touch.
        val view = CaptureFlashView(this).apply {
            this.searching = searching
            animateSearch = animationsAllowed()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val params = windowParams(size, size).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            this.x = x - size / 2
            this.y = y - size / 2
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return null
        captureFlash = view
        if (!searching) handler.postDelayed(hideCaptureFlash, CAPTURE_FLASH_MS)
        return view
    }

    private fun clearCaptureFlash() {
        handler.removeCallbacks(hideCaptureFlash)
        captureFlash?.let { runCatching { wm.removeViewImmediate(it) } }
        captureFlash = null
    }

    private class CaptureFlashView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        var searching = false
        var animateSearch = true

        override fun onDraw(canvas: Canvas) {
            val size = minOf(width, height).toFloat()
            val radius = size * .43f
            if (searching) {
                val cx = width / 2f
                val cy = height / 2f
                val angle = if (animateSearch) (android.os.SystemClock.uptimeMillis() % 1200L) * .3f else -90f
                paint.strokeWidth = size * .08f
                paint.color = 0x88FFFFFF.toInt()
                canvas.drawCircle(cx, cy, radius, paint)
                paint.strokeWidth = size * .13f
                paint.color = Color.WHITE
                canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, angle, 90f, false, paint)
                if (animateSearch && isAttachedToWindow) postInvalidateOnAnimation()
                return
            }
            paint.strokeWidth = size * .13f
            paint.color = Color.WHITE
            canvas.drawCircle(width / 2f, height / 2f, radius, paint)
            paint.strokeWidth = size * .07f
            paint.color = 0xFF00A85A.toInt()
            canvas.drawCircle(width / 2f, height / 2f, radius, paint)
        }
    }

    private class InlineResultView(context: Context, val showsSource: Boolean) : FrameLayout(context) {
        val sourceText = ShimmerTextView(context)
    }

    private open class SelectableTextView(context: Context) : TextView(context) {
        var prepareSelection: (((() -> Boolean)) -> Boolean)? = null
        var onSelectionChanged: ((Boolean) -> Unit)? = null
        var selectionMode: ActionMode? = null
        var focusOnlyOnLongPress = false
        private var pressedLink: URLSpan? = null
        private var downX = 0f
        private var downY = 0f

        private fun linkAt(x: Float, y: Float): URLSpan? {
            val layout = layout ?: return null
            val value = text as? Spanned ?: return null
            val px = x - totalPaddingLeft + scrollX
            val py = y - totalPaddingTop + scrollY
            if (py < 0 || py >= layout.height) return null
            val line = layout.getLineForVertical(py.toInt())
            if (px < layout.getLineLeft(line) || px > layout.getLineRight(line)) return null
            val offset = layout.getOffsetForHorizontal(line, px)
            return value.getSpans(offset, offset, URLSpan::class.java).firstOrNull {
                offset >= value.getSpanStart(it) && offset < value.getSpanEnd(it)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pressedLink = linkAt(event.x, event.y)
                    downX = event.x
                    downY = event.y
                    if (pressedLink != null) {
                        super.onTouchEvent(event)
                        return true
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val slop = ViewConfiguration.get(context).scaledTouchSlop
                    if (kotlin.math.hypot(event.x - downX, event.y - downY) > slop) pressedLink = null
                }
                MotionEvent.ACTION_CANCEL -> pressedLink = null
                MotionEvent.ACTION_UP -> {
                    val link = pressedLink
                    pressedLink = null
                    if (link != null && linkAt(event.x, event.y) === link &&
                        event.eventTime - event.downTime < ViewConfiguration.getLongPressTimeout() &&
                        selectedText() == null
                    ) {
                        val cancel = MotionEvent.obtain(event)
                        cancel.action = MotionEvent.ACTION_CANCEL
                        try { super.onTouchEvent(cancel) } finally { cancel.recycle() }
                        link.onClick(this)
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }

        override fun onSelectionChanged(selStart: Int, selEnd: Int) {
            super.onSelectionChanged(selStart, selEnd)
            onSelectionChanged?.invoke(selStart >= 0 && selEnd >= 0 && selStart != selEnd)
        }

        fun selectedText(): String? {
            val start = minOf(selectionStart, selectionEnd)
            val end = maxOf(selectionStart, selectionEnd)
            return if (start >= 0 && end > start && end <= text.length)
                text.subSequence(start, end).toString() else null
        }

        override fun performLongClick(): Boolean {
            pressedLink = null
            val prepare = prepareSelection
            if (prepare != null && !hasWindowFocus()) return prepare { super.performLongClick() }
            return super.performLongClick()
        }
    }

    /** Web links retain selection behavior and launch only in response to a user tap. */
    private fun enableWebLinks(view: SelectableTextView) {
        val value = SpannableStringBuilder(view.text)
        Linkify.addLinks(value, Linkify.WEB_URLS)
        value.getSpans(0, value.length, URLSpan::class.java).forEach { span ->
            val start = value.getSpanStart(span)
            val end = value.getSpanEnd(span)
            val flags = value.getSpanFlags(span)
            val url = span.url
            value.removeSpan(span)
            value.setSpan(object : URLSpan(url) {
                override fun onClick(widget: View) {
                    val uri = runCatching { Uri.parse(url) }.getOrNull()
                    if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) return
                    val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (runCatching { startActivity(intent) }.isFailure) {
                        notifyUser(wording("تعذّر فتح الرابط.", "Could not open link."))
                    }
                }
            }, start, end, flags)
        }
        view.setLinkTextColor(0xFF3187F4.toInt())
        view.setText(value, TextView.BufferType.SPANNABLE)
    }

    private class ShimmerTextView(context: Context) : SelectableTextView(context) {
        private val paint = Paint()
        var shimmerPosition = -1f
            set(value) { field = value; invalidate() }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (shimmerPosition < 0 || width == 0) return
            val center = width * (shimmerPosition * 1.6f - .3f)
            val band = width * .22f
            paint.shader = LinearGradient(center - band, 0f, center + band, 0f,
                intArrayOf(Color.TRANSPARENT, 0x35FFFFFF, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        }
    }

    private fun enableTextSelection(
        textView: SelectableTextView,
        sourcePackage: String,
        focusOnLongPress: Boolean = false,
        selectionWindow: () -> View? = { inlineView }
    ) {
        textView.setTextIsSelectable(true)
        // A selectable TextView otherwise consumes the first tap to gain focus.
        // The preview needs that tap to open tools; enable focus for a long press instead.
        textView.focusOnlyOnLongPress = focusOnLongPress
        if (focusOnLongPress) textView.isFocusableInTouchMode = false
        textView.showSoftInputOnFocus = false
        textView.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                textView.selectionMode = mode
                return true
            }
            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean = false
            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                if (item.itemId != android.R.id.copy) return false
                textView.selectedText()?.let { if (copy(it, sourcePackage)) mode.finish() }
                return true
            }
            override fun onDestroyActionMode(mode: ActionMode) {
                if (textView.selectionMode === mode) textView.selectionMode = null
                leaveTextSelection(textView, selectionWindow())
                if (focusOnLongPress) textView.isFocusableInTouchMode = false
            }
        }
        textView.prepareSelection = { start ->
            val card = selectionWindow()
            val params = card?.layoutParams as? WindowManager.LayoutParams
            if (card == null || params == null) false else {
                if (focusOnLongPress) textView.isFocusableInTouchMode = true
                val oldFlags = params.flags
                val observer = card.viewTreeObserver
                val listener = object : ViewTreeObserver.OnWindowFocusChangeListener {
                    override fun onWindowFocusChanged(hasFocus: Boolean) {
                        if (!hasFocus) return
                        if (observer.isAlive) observer.removeOnWindowFocusChangeListener(this)
                        if (selectionWindow() === card && botEditorPanel !== card) {
                            if (textView.rootView !== card.rootView) {
                                restoreSelectionWindow(card)
                                return
                            }
                            textView.requestFocus()
                            if (!start()) {
                                leaveTextSelection(textView, selectionWindow())
                                if (focusOnLongPress) textView.isFocusableInTouchMode = false
                            }
                        }
                    }
                }
                observer.addOnWindowFocusChangeListener(listener)
                params.flags = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or
                    WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
                if (runCatching { wm.updateViewLayout(card, params) }.isFailure) {
                    params.flags = oldFlags
                    if (observer.isAlive) observer.removeOnWindowFocusChangeListener(listener)
                    if (focusOnLongPress) textView.isFocusableInTouchMode = false
                    false
                } else {
                    textView.requestFocus()
                    true
                }
            }
        }
    }

    // Some Android versions omit the floating toolbar over an accessibility overlay.
    // Keep selection actions in the owning card so they do not depend on another window.
    private fun textSelectionActions(
        textView: SelectableTextView,
        sourcePackage: String,
        selectionWindow: () -> View? = { inlineView }
    ) = centeredLensActions(LinearLayout(this).apply {
        layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        addView(button(wording("نسخ المحدد", "Copy selection")) {
            val selected = textView.selectedText() ?: return@button
            if (copy(selected, sourcePackage)) {
                textView.selectionMode?.finish()
                (textView.text as? Spannable)?.let(Selection::removeSelection)
                leaveTextSelection(textView, selectionWindow())
            }
        }.apply { addButtonIcon(R.drawable.ic_archive_copy, size = 18) }, LinearLayout.LayoutParams(-2, -1))
        addView(button(wording("تحديد الكل", "Select all")) {
            (textView.text as? Spannable)?.let { Selection.setSelection(it, 0, it.length) }
        }.apply { addButtonIcon(R.drawable.ic_toolbar_edit_text_mode, size = 18) }, LinearLayout.LayoutParams(-2, -1))
        addView(button(wording("إنهاء التحديد", "Done selecting")) {
            textView.selectionMode?.finish()
            (textView.text as? Spannable)?.let(Selection::removeSelection)
            leaveTextSelection(textView, selectionWindow())
        }.apply { addButtonIcon(R.drawable.ic_close, size = 18) }, LinearLayout.LayoutParams(-2, -1))
    }).apply { visibility = View.GONE }

    private fun beginTextSelection(textView: SelectableTextView) {
        val selectAll = {
            textView.requestFocus()
            val started = textView.onTextContextMenuItem(android.R.id.selectAll)
            (textView.text as? Spannable)?.let { Selection.setSelection(it, 0, it.length) }
            started
        }
        if (textView.hasWindowFocus()) selectAll() else textView.prepareSelection?.invoke(selectAll)
    }

    private fun addSelectionActions(
        container: LinearLayout,
        textView: SelectableTextView,
        sourcePackage: String,
        selectionWindow: () -> View? = { inlineView }
    ) {
        val controls = textSelectionActions(textView, sourcePackage, selectionWindow)
        container.addView(controls, LinearLayout.LayoutParams(-1, dp(48)))
        textView.onSelectionChanged = { selected ->
            controls.visibility = if (selected) View.VISIBLE else View.GONE
        }
    }

    private fun leaveTextSelection(textView: TextView, card: View?) {
        if (card == null || botEditorPanel === card) return
        if (textView.rootView !== card.rootView) return
        textView.clearFocus()
        restoreSelectionWindow(card)
        if ((textView as? SelectableTextView)?.focusOnlyOnLongPress == true) {
            textView.isFocusableInTouchMode = false
        }
    }

    private fun restoreSelectionWindow(card: View) {
        val params = card.layoutParams as? WindowManager.LayoutParams ?: return
        params.flags = (params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) and
            WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM.inv()
        runCatching { wm.updateViewLayout(card, params) }
    }

    private fun openPanel(source: BubbleCapture?, lensMiss: Boolean = false, languagePicker: Boolean = false) {
        stopEditorFocusPulse()
        endDrag()
        closeInline()
        closePanel()
        if (locked || bubble == null) return
        capture = source
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(12), dp(8), dp(12), dp(10))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            bindAppearance { background = shape(backgroundColor, 22) }
            clipToOutline = true
            elevation = dp(10).toFloat()
            addView(content)
        }
        val bounds = panelBounds(screen())
        val params = windowParams(bounds.width(), bounds.height()).apply {
            x = bounds.left
            y = bounds.top
        }
        if (runCatching { wm.addView(scroll, params) }.isFailure) {
            capture = null
            return
        }
        panel = scroll
        body = content
        styleBubble()
        handler.postDelayed(expire, 120_000)
        if (languagePicker) showLanguages(pin = true, forAutomaticMode = true) else showTools(lensMiss)
    }

    private fun panelBounds(frame: Rect): Rect {
        val width = minOf(dp(420), frame.width().coerceAtLeast(1))
        val height = minOf(dp(480), (frame.height() * 2 / 3).coerceAtLeast(1))
        val x = frame.left + (frame.width() - width) / 2
        return Rect(x, frame.bottom - height, x + width, frame.bottom)
    }

    private fun updatePanelGeometry(frame: Rect) {
        val view = panel ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        val bounds = panelBounds(frame)
        if (params.width != bounds.width() || params.height != bounds.height() ||
            params.x != bounds.left || params.y != bounds.top) {
            params.width = bounds.width()
            params.height = bounds.height()
            params.x = bounds.left
            params.y = bounds.top
            runCatching { wm.updateViewLayout(view, params) }
        }
    }

    private fun closePanel() {
        handler.removeCallbacks(expire)
        removeOrbit()
        leaveBotEditor()
        work?.cancel()
        work = null
        capture = null
        body?.removeAllViews()
        body = null
        panel?.let { runCatching { wm.removeViewImmediate(it) } }
        panel = null
    }

    @Suppress("DEPRECATION")
    private fun screenWithoutKeyboard(): Rect =
        if (Build.VERSION.SDK_INT >= 30) {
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
    private fun screen(): Rect {
        val frame = screenWithoutKeyboard()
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
    private fun appearanceFor(config: Configuration): BubbleAppearance = bubbleAppearance(
        appearanceMode, appearanceStyle, config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    )
    private val appearance get() = appliedAppearance ?: appearanceFor(resources.configuration)
    private val dark get() = appearance.dark
    private val backgroundColor get() = appearance.background
    private val cardColor get() = appearance.card
    private val textColor get() = appearance.text

    private fun updateAppearance(config: Configuration) {
        val next = appearanceFor(config)
        if (next == appliedAppearance) return
        appliedAppearance = next
        refreshAppearance(inlineView)
        refreshAppearance(panel)
        refreshAppearance(chatCard)
    }

    private fun <T : View> T.bindAppearance(update: T.() -> Unit): T {
        setTag(com.example.R.id.bubble_theme_binding, Runnable { update(this) })
        update(this)
        return this
    }

    private fun refreshAppearance(view: View?) {
        if (view == null) return
        (view.getTag(com.example.R.id.bubble_theme_binding) as? Runnable)?.run()
        if (view is ViewGroup) for (i in 0 until view.childCount) refreshAppearance(view.getChildAt(i))
    }

    private class BubbleDiffSpan(val kind: DiffKind, color: Int) : ForegroundColorSpan(color)
    private fun diffColor(kind: DiffKind): Int = when (kind) {
        DiffKind.CORRECTED_ADDED -> if (dark) 0xFF20B99B.toInt() else 0xFF006C50.toInt()
        else -> if (dark) 0xFFEF5350.toInt() else 0xFFB3261E.toInt()
    }
    private fun refreshDiffColors(view: TextView) {
        val text = view.text as? Spannable ?: return
        text.getSpans(0, text.length, BubbleDiffSpan::class.java).forEach { span ->
            val start = text.getSpanStart(span)
            val end = text.getSpanEnd(span)
            val flags = text.getSpanFlags(span)
            text.removeSpan(span)
            text.setSpan(BubbleDiffSpan(span.kind, diffColor(span.kind)), start, end, flags)
        }
    }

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

    private fun windowReadAction() =
        PanelAction(wording("قراءة النص الظاهر", "Read visible text"), R.drawable.ic_toolbar_text_edit) {
            work?.cancel()
            resetBody(wording("قراءة نص النافذة", "Read window text"))
            message(wording("جارٍ القراءة…", "Reading…"))
            work = scope.launch {
                val diagnostics = if (com.example.BuildConfig.DEBUG) AccessibilityReadDiagnostics() else null
                var status = AccessibilityReadDiagnostics.Status.UNAVAILABLE
                try {
                    val result = withContext(Dispatchers.IO) {
                        val tree = root(diagnostics) ?: return@withContext null
                        try {
                            val blocks = tree.visibleTextBlocks(diagnostics)
                            status = AccessibilityReadDiagnostics.Status.COMPLETE
                            if (blocks.isEmpty()) return@withContext null
                            BubbleCapture(tree.windowId, tree.packageName.toString(),
                                blocks.joinToString("\n") { it.text }, null, blocks = blocks)
                        } finally {
                            tree.releaseNode()
                        }
                    }
                    val current = if (result != null && panel != null && !locked) root() else null
                    val valid = result != null && current != null && current.windowId == result.windowId &&
                        current.packageName?.toString() == result.packageName
                    current?.releaseNode()
                    if (result != null && !valid) {
                        status = AccessibilityReadDiagnostics.Status.DISCARDED
                        diagnostics?.count(AccessibilityReadDiagnostics.Reason.WINDOW_CHANGED)
                    }
                    if (panel == null || locked) return@launch
                    if (valid) {
                        capture = result
                        showTools()
                    } else showWindowReadFailure()
                } catch (cancelled: CancellationException) {
                    status = AccessibilityReadDiagnostics.Status.CANCELLED
                    throw cancelled
                } catch (_: Exception) {
                    status = AccessibilityReadDiagnostics.Status.ERROR
                    diagnostics?.count(AccessibilityReadDiagnostics.Reason.READ_ERROR)
                    if (panel != null && !locked) showWindowReadFailure()
                } finally {
                    diagnostics?.report(status)
                }
            }
        }

    private fun showWindowReadFailure() {
        message(wording("لا يوجد نص متاح أو تغيّرت النافذة.", "No accessible text or the window changed."))
        panelActions(listOf(windowReadAction()))
    }

    private var lensInputReceiver: android.os.ResultReceiver? = null
    private var chatCard: LinearLayout? = null
    private var chatCardObserver: Job? = null
    private var chatIndicatorObserver: Job? = null
    private var chatPulse: ValueAnimator? = null
    private var chatBadge = false to false

    private inner class ChatHandle : TextView(this@AiBubbleService) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val outline = RectF()
        var indicator = LensChatIndicator.NONE
        var glow = 1f

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val barWidth = minOf(width, dp(DOCKED_HANDLE_WIDTH_DP)).toFloat()
            val barLeft = if (prefs.getBoolean(BubblePreferences.RIGHT, true)) width - barWidth else 0f
            val center = barLeft + barWidth / 2f
            paint.color = 0xFFBFE8D4.toInt()
            when (indicator) {
                LensChatIndicator.NONE -> Unit
                LensChatIndicator.DOT -> {
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(center, height * .22f, minOf(dp(3).toFloat(), barWidth / 2f), paint)
                }
                LensChatIndicator.PULSE -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = dp(2).toFloat()
                    paint.alpha = (glow * 255).toInt()
                    val inset = paint.strokeWidth / 2f
                    outline.set(barLeft + inset, inset, barLeft + barWidth - inset, height - inset)
                    canvas.drawRoundRect(outline, dp(4).toFloat(), dp(4).toFloat(), paint)
                }
            }
        }
    }

    private fun updateChatIndicator(allowPulse: Boolean = true) {
        val handle = bubble as? ChatHandle ?: return
        val indicator = lensChatIndicator(chatBadge.first, chatBadge.second, chatCard != null,
            chatBadge.first && allowPulse && !draggingBubble && !touchingBubble &&
                dockAnimation == null && animationsAllowed())
        handle.indicator = indicator
        if (indicator == LensChatIndicator.PULSE) {
            if (chatPulse == null) {
                chatPulse = ValueAnimator.ofFloat(.32f, 1f).apply {
                    duration = 900L
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    addUpdateListener {
                        handle.glow = it.animatedValue as Float
                        handle.invalidate()
                    }
                    start()
                }
            }
        } else {
            chatPulse?.cancel()
            chatPulse = null
        }
        updateLensLabel()
        handle.invalidate()
    }

    private fun updateChatGeometry(frame: Rect) {
        val card = chatCard ?: return
        val params = card.layoutParams as? WindowManager.LayoutParams ?: return
        val width = minOf(dp(420), (frame.width() - dp(20)).coerceAtLeast(1))
        val height = minOf(dp(560), (frame.height() - dp(20)).coerceAtLeast(1))
        val x = frame.left + (frame.width() - width) / 2
        val y = frame.top + (frame.height() - height) / 2
        if (params.width == width && params.height == height && params.x == x && params.y == y) return
        params.width = width
        params.height = height
        params.x = x
        params.y = y
        runCatching { wm.updateViewLayout(card, params) }
    }

    private fun releaseChatFocus() {
        val card = chatCard ?: return
        val params = card.layoutParams as? WindowManager.LayoutParams ?: return
        if (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0) return
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(card.windowToken, 0)
        card.findFocus()?.clearFocus()
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        runCatching { wm.updateViewLayout(card, params) }
    }

    private fun hideLensChat() {
        val card = chatCard ?: return
        releaseChatFocus()
        chatCard = null
        chatCardObserver?.cancel()
        chatCardObserver = null
        app.chatWorkspace.showLensWindow(false)
        runCatching { wm.removeViewImmediate(card) }
        updateChatIndicator()
    }

    private fun showLensChat(quotedText: String? = null) {
        if (!connected || locked || bubble == null) return
        cancelOcr()
        closeInline()
        closePanel()
        hideLensChat()
        val chat = app.chatWorkspace
        val id = chat.lensWindow()
        if (!quotedText.isNullOrBlank()) {
            val draft = chat.state.value.windows.getValue(id).draft
            chat.setLensDraft(id, listOf(draft, quotedText).filter { it.isNotBlank() }.joinToString("\n\n"))
        }
        val card = object : LinearLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP) hideLensChat()
                return true
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = shape(0xF5131716.toInt(), 24, 0xFF383E3A.toInt())
            setPadding(dp(10), dp(6), dp(10), dp(6))
            clipToOutline = true
            isFocusableInTouchMode = true
        }
        fun requestInput(voice: Boolean) {
            if (chatCard !== card || lensInputReceiver != null) return
            val receiver = object : android.os.ResultReceiver(handler) {
                @Suppress("DEPRECATION")
                override fun onReceiveResult(code: Int, data: android.os.Bundle?) {
                    if (lensInputReceiver !== this) return
                    lensInputReceiver = null
                    if (chat.lensWindowId != id) return
                    // Interrupts and configuration changes can remove the old card while the picker owns focus.
                    if (chatCard == null) showLensChat()
                    if (code == 1) notifyUser(wording("الخدمة غير متاحة", "Service unavailable"))
                    val text = data?.getString("text")
                    if (!text.isNullOrBlank()) {
                        val draft = chat.state.value.windows.getValue(id).draft
                        chat.setLensDraft(id, listOf(draft, text).filter { it.isNotBlank() }.joinToString(" "))
                    }
                    val uri = data?.getParcelable<android.net.Uri>("uri") ?: return
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            runCatching { com.example.ui.readChatAttachment(this@AiBubbleService, uri) }.getOrNull()
                        }
                        val window = chat.state.value.windows[id] ?: return@launch
                        if (file != null) chat.setLensAttachments(id, window.draftAttachments + file)
                        else notifyUser(wording("تعذّر إرفاق الملف", "Attachment unavailable"))
                    }
                }
            }
            lensInputReceiver = receiver
            hideLensChat()
            try {
                startActivity(Intent(this, LensInputActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra("receiver", receiver).putExtra("voice", voice)
                    .putExtra("language", if (isAr) "ar" else "en"))
            } catch (_: Exception) {
                receiver.send(1, null)
            }
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(ImageView(this).apply { setImageResource(R.drawable.bubble_emblem) },
            LinearLayout.LayoutParams(dp(36), dp(36)))
        val title = textView(wording("دردشة العدسة", "Lens chat"), 17, bold = true).apply {
            bindAppearance { setTextColor(Color.WHITE) }
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        header.addView(title,
            LinearLayout.LayoutParams(0, -2, 1f))
        val newChat = button("+") {
            if (chatCard === card && chat.transferLens(id, activate = false)) showLensChat()
        }.apply {
            textSize = 24f
            contentDescription = wording("محادثة جديدة", "New chat")
        }
        header.addView(newChat, LinearLayout.LayoutParams(dp(48), dp(48)))
        fun mic() = ImageButton(this).apply {
            setImageResource(R.drawable.ic_archive_voice)
            setColorFilter(0xFF53D8AA.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(11), dp(11), dp(11), dp(11))
            contentDescription = wording("تحدث", "Speak")
            setOnClickListener { requestInput(true) }
        }
        header.addView(ImageButton(this).apply {
            setImageResource(R.drawable.ic_lens_minimize)
            imageTintList = ColorStateList.valueOf(0xFF53D8AA.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            contentDescription = wording("تصغير", "Minimize")
            setOnClickListener { hideLensChat() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        // Keep actions reachable in landscape or when the keyboard leaves a short viewport.
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(ScrollView(this).apply {
            isFillViewport = true
            addView(body)
        }, LinearLayout.LayoutParams(-1, -1))
        body.addView(header)
        val navigation = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        navigation.addView(ImageButton(this).apply {
            setImageResource(R.drawable.ic_lens_back)
            imageTintList = ColorStateList.valueOf(0xFF53D8AA.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            contentDescription = wording("العودة إلى الأدوات", "Back to tools")
            setOnClickListener {
                hideLensChat()
                openPanel(read { it.captureEditor() })
            }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        navigation.addView(textView(wording("محادثة مؤقتة", "Temporary chat"), 12)
            .bindAppearance { setTextColor(0xFFBFE8D4.toInt()) }.apply { setPaddingRelative(dp(8), 0, 0, 0) },
            LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(navigation)
        val divider = View(this).apply {
            bindAppearance { setBackgroundColor(ColorUtils.setAlphaComponent(textColor, 40)) }
        }
        body.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        val conversation = LinearLayout(this).apply {
            tag = "lens_chat_messages"
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(8), dp(2), dp(8))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(conversation)
        }
        body.addView(scroll, LinearLayout.LayoutParams(-1, dp(112), 1f))
        val status = textView("", 13).apply {
            setPadding(dp(4), dp(4), dp(4), dp(4))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        body.addView(status)
        val composer = LinearLayout(this).apply {
            tag = "lens_chat_composer"
            orientation = LinearLayout.VERTICAL
            bindAppearance { background = shape(0xFF242927.toInt(), 20, 0xFF414844.toInt()) }
            setPadding(dp(8), dp(4), dp(8), dp(6))
        }
        val entry = EditText(this).apply {
            hint = wording("رسالتك", "Your message")
            contentDescription = hint
            maxLines = 3
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            textSize = 16f
            minHeight = dp(48)
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(6), dp(10), dp(6), dp(4))
            bindAppearance {
                setTextColor(Color.WHITE)
                setHintTextColor(ColorUtils.setAlphaComponent(Color.WHITE, 150))
                setBackgroundColor(Color.TRANSPARENT)
            }
            setText(chat.state.value.windows.getValue(id).draft)
            setSelection(length())
            doAfterTextChanged { chat.setLensDraft(id, it.toString()) }
        }
        entry.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                val params = card.layoutParams as? WindowManager.LayoutParams
                if (params != null && params.flags and (WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM) != 0) {
                    val previous = params.flags
                    params.flags = previous and (WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM).inv()
                    if (runCatching { wm.updateViewLayout(card, params) }.isFailure) params.flags = previous
                }
            }
            false
        }
        val files = LinearLayout(this)
        composer.addView(HorizontalScrollView(this).apply { addView(files) })
        composer.addView(entry, LinearLayout.LayoutParams(-1, -2))
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val composerActions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        var sending = false
        fun withChatConfig(action: (AiProviderConfig) -> Unit) {
            if (sending) return
            sending = true
            scope.launch {
                try {
                    val config = app.settingsRepository.chatAiConfigFlow.first()
                    if (chatCard === card) action(config)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    notifyUser(wording("تعذّر قراءة إعدادات الدردشة.", "Could not read chat settings."))
                } finally {
                    sending = false
                }
            }
        }
        val send = ImageButton(this).apply {
            contentDescription = wording("إرسال", "Send")
            setImageResource(R.drawable.ic_send)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            bindAppearance {
                setColorFilter(Color.WHITE)
                setBackgroundColor(Color.TRANSPARENT)
            }
            isEnabled = false
            setOnClickListener {
                withChatConfig { config ->
                    val draft = entry.text.toString().trim()
                    if (chat.send(draft, chat.state.value.windows.getValue(id).draftAttachments, config, web = false, deep = false, windowId = id) != null) {
                        chat.setLensAttachments(id, emptyList())
                        entry.setText("")
                    }
                }
            }
        }
        val stop = ImageButton(this).apply {
            contentDescription = wording("إيقاف الرد", "Stop reply")
            setImageResource(R.drawable.ic_lens_stop)
            imageTintList = ColorStateList.valueOf(0xFFE5484D.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            visibility = View.GONE
            setOnClickListener { chat.stop(id) }
        }
        val resume = button(wording("متابعة الرد", "Continue reply")) {
            withChatConfig { config -> chat.continueResponse(config, deep = false, windowId = id) }
        }
        val retry = button(wording("إعادة الرد", "Retry")) {
            withChatConfig { config -> chat.regenerate(config, web = false, deep = false, windowId = id) }
        }
        var saving = false
        val save = button(wording("نقل إلى سجل الدردشة", "Move to chat history")) {
            if (!saving) {
                saving = true
                scope.launch {
                    try {
                        if (chat.moveLensToHistory(id)) {
                            if (chatCard === card) hideLensChat()
                            notifyUser(wording("نُقلت المحادثة إلى السجل.", "Moved chat to history."))
                        } else {
                            notifyUser(wording("تعذّر نقل المحادثة إلى السجل.", "Could not move chat to history."))
                        }
                    } finally {
                        saving = false
                    }
                }
            }
        }
        listOf(resume, retry, save).forEach { controls.addView(it) }
        composerActions.addView(mic(), LinearLayout.LayoutParams(dp(48), dp(48)))
        composerActions.addView(ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_add)
            contentDescription = wording("إرفاق ملف", "Attach file")
            setBackgroundColor(Color.TRANSPARENT)
            setColorFilter(Color.WHITE)
            setOnClickListener { requestInput(false) }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        composerActions.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(controls)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val primaryAction = FrameLayout(this).apply {
            addView(send, FrameLayout.LayoutParams(dp(48), dp(48)))
            addView(stop, FrameLayout.LayoutParams(dp(48), dp(48)))
        }
        composerActions.addView(primaryAction, LinearLayout.LayoutParams(dp(48), dp(48)))
        composer.addView(composerActions, LinearLayout.LayoutParams(-1, -2))
        body.addView(composer, LinearLayout.LayoutParams(-1, -2))
        val footer = LinearLayout(this)
        footer.addView(button(wording("فتح في التطبيق", "Open in app")) {
            if (chatCard !== card || saving) return@button
            try {
                startActivity(Intent(this, com.example.MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(com.example.ChatGenerationService.EXTRA_OPEN_CHAT, true))
                if (chat.transferLens(id, activate = true)) hideLensChat()
            } catch (_: Exception) {
                notifyUser(wording("تعذّر فتح التطبيق", "Could not open app"))
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(ImageButton(this).apply {
            setImageResource(R.drawable.ic_close)
            imageTintList = ColorStateList.valueOf(0xFFE5484D.toInt())
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            contentDescription = wording("إغلاق", "Close")
            setOnClickListener { hideLensChat() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        body.addView(footer)
        val params = windowParams(1, 1).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            flags = (flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
        }
        val frame = screen()
        params.width = minOf(dp(420), (frame.width() - dp(20)).coerceAtLeast(1))
        params.height = minOf(dp(560), (frame.height() - dp(20)).coerceAtLeast(1))
        params.x = frame.left + (frame.width() - params.width) / 2
        params.y = frame.top + (frame.height() - params.height) / 2
        if (runCatching { wm.addView(card, params) }.isFailure) {
            notifyUser(wording("تعذّر فتح الدردشة العائمة.", "Could not open floating chat."))
            return
        }
        chatCard = card
        card.requestFocus()
        chat.showLensWindow(true)
        updateChatIndicator()
        chatCardObserver = scope.launch {
            var previous = emptyList<ChatMessage>()
            var previousBusy = false
            var previousFiles = emptyList<com.example.ui.ChatAttachment>()
            chat.state.map { it.windows[id] }.distinctUntilChanged().collect { window ->
                if (window == null) return@collect
                if (entry.text.toString() != window.draft) {
                    entry.setText(window.draft)
                    entry.setSelection(entry.length())
                }
                if (previousFiles != window.draftAttachments) {
                    previousFiles = window.draftAttachments
                    files.removeAllViews()
                    previousFiles.forEach { file ->
                        files.addView(button(file.name + " ×") { chat.setLensAttachments(id, previousFiles - file) })
                    }
                }
                newChat.isEnabled = window.messages.isNotEmpty() || window.draft.isNotBlank() || previousFiles.isNotEmpty()
                val currentTitle = window.title.ifBlank { wording("دردشة العدسة", "Lens chat") }
                if (title.text.toString() != currentTitle) title.text = currentTitle
                if (previous != window.messages || previousBusy != window.busy) {
                    var common = 0
                    while (common < minOf(previous.size, window.messages.size) &&
                        previous[common] == window.messages[common]) common++
                    if (previousBusy != window.busy && common == window.messages.size && common > 0) common--
                    val atBottom = !scroll.canScrollVertically(1)
                    window.messages.drop(common).forEachIndexed { index, message ->
                        val slot = common + index
                        val label = (conversation.getChildAt(slot) as? TextView) ?: textView("", 15).also {
                            it.setPadding(dp(12), dp(10), dp(12), dp(10))
                            it.textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                            it.gravity = Gravity.START
                            conversation.addView(it, LinearLayout.LayoutParams(-1, -2).apply {
                                bottomMargin = dp(8)
                            })
                        }
                        val labelStyle = message.isUser to message.isError
                        if (label.tag != labelStyle) {
                            label.tag = labelStyle
                            label.bindAppearance {
                                setTextColor(if (labelStyle.second) {
                                    if (dark) 0xFFFFA99B.toInt() else 0xFF9D2C20.toInt()
                                } else Color.WHITE)
                                background = if (labelStyle.first) shape(0xFF204238.toInt(), 16) else null
                            }
                        }
                        val content = if (message.isUser) (listOf(message.text) + message.attachments.map { it.name }).joinToString("\n") else
                            message.parsedAssistant(window.busy).answer
                        label.text = content
                        label.contentDescription = if (message.isUser) wording("أنت: ", "You: ") + content
                            else wording("المساعد: ", "Assistant: ") + content
                    }
                    while (conversation.childCount > window.messages.size) conversation.removeViewAt(conversation.childCount - 1)
                    previous = window.messages
                    if (atBottom) scroll.post { scroll.scrollTo(0, conversation.height) }
                }
                previousBusy = window.busy
                val notice = when {
                    window.busy && window.backgroundUnavailable -> wording(
                        "الرد جارٍ؛ قد يتوقف إذا أغلق النظام التطبيق.", "Reply in progress; it may stop if Android closes the app.")
                    window.busy -> wording("جارٍ الرد…", "Replying…")
                    else -> window.error.orEmpty()
                }
                if (status.text.toString() != notice) status.text = notice
                status.setTextColor(if (window.busy) 0xFFBFE8D4.toInt() else 0xFFFFA99B.toInt())
                status.visibility = if (notice.isEmpty()) View.GONE else View.VISIBLE
                send.isEnabled = !window.busy && (window.draft.isNotBlank() || window.draftAttachments.isNotEmpty())
                send.alpha = if (send.isEnabled) 1f else .4f
                send.visibility = if (window.busy) View.GONE else View.VISIBLE
                stop.visibility = if (window.busy) View.VISIBLE else View.GONE
                resume.visibility = if (!window.busy && window.messages.lastOrNull()?.responseIncomplete == true) View.VISIBLE else View.GONE
                retry.visibility = if (!window.busy && window.messages.isNotEmpty()) View.VISIBLE else View.GONE
                save.visibility = retry.visibility
            }
        }
    }

    private fun showTools(lensMiss: Boolean = false) {
        resetBody(wording("أدوات الكتابة", "Writing tools"))
        undoLastApply?.let { undo ->
            panelActions(listOf(PanelAction(wording("تراجع عن التطبيق", "Undo last apply"), R.drawable.ic_archive_undo) {
                val restored = runCatching { root()?.let(undo) == true }.getOrDefault(false)
                undoLastApply = null
                if (restored) closePanel()
                else {
                    showTools(lensMiss)
                    notifyUser(wording("تغيّر الحقل؛ تعذّر التراجع.", "The field changed; could not undo."))
                }
            }))
        }
        val settings = mutableListOf(
            PanelAction(wording("إنشاء بوت", "Create bot"), android.R.drawable.ic_input_add, ::showBotEditor),
            PanelAction(wording("إضافة بوت للأدوات", "Add bots to tools"), R.drawable.ic_bot_group) { showBotSelection() },
            PanelAction(wording("بوتات بطاقة المعاينة", "Preview card bots"), R.drawable.ic_lens_tools) { showBotSelection(preview = true) }
        )
        val selected = prefs.getStringSet(BubblePreferences.TOOLS, BubblePreferences.defaultTools).orEmpty()
        if (BuiltinBotAction.TRANSLATE.id in selected) {
            settings += PanelAction(wording("لغة الترجمة الثابتة", "Fixed translation language"), R.drawable.ic_archive_language) {
                showLanguages(pin = true)
            }
        }
        val item = capture
        if (item == null) {
            val focusedField = !lensMiss && runCatching { root()?.hasFocusedBubbleEditor() == true }.getOrDefault(false)
            message(
                if (lensMiss) wording("لا يوجد نص متاح عند هذه النقطة.", "No accessible text at that point.")
                else if (focusedField) wording("الحقل نشط، ولا يوجد نص متاح فيه بعد.", "The field is focused, but no text is available yet.")
                else wording("ضع المؤشر في حقل نص أو استخدم العدسة لقراءة نص ظاهر.", "Focus a text field or use the lens on visible text.")
            )
            panelActions(listOf(PanelAction(wording("قراءة الحقل النشط", "Read focused field"), R.drawable.ic_toolbar_edit_text_mode) {
                capture = read { it.captureEditor() }
                if (capture == null) showError(wording("لا يوجد نص متاح في الحقل النشط.", "No text available in the focused field."))
                else showTools()
            }))
        } else {
            preview(item, if (item.canApply) wording("النص القابل للتحرير", "Editable text") else wording("النص الأصلي", "Original text"))
        }
        val quick = mutableListOf(
            PanelAction(wording("دردشة العدسة", "Lens chat"), R.drawable.ic_archive_chat) { showLensChat() }
        )
        if (item != null) quick += PanelAction(wording("نسخ الأصل", "Copy original"), R.drawable.ic_archive_copy) {
            if (copy(item.text, item.packageName, original = true)) closePanel()
        }
        quick += PanelAction(wording("عدسة النص", "Text lens"), R.drawable.ic_search) {
            closePanel()
            notifyUser(wording("اسحب الفقاعة ثم أفلتها فوق النص", "Drag the bubble and release over text"))
        }
        quick += windowReadAction()
        panelActions(quick)
        if (item == null) {
            sectionTitle(wording("التخصيص", "Customize"))
            panelActions(settings)
            return
        }

        sectionTitle(wording("الأدوات", "Tools"))
        val buttons = BuiltinBotAction.entries.filter { it.id in selected }.map { action ->
            PanelAction(wording(action.labelAr, action.labelEn), action.lensIcon()) {
                if (action == BuiltinBotAction.TRANSLATE) translateFromTools() else runTool(action = action)
            }
        }.toMutableList()
        BubbleExtraTool.entries.filter { it.id in selected }.forEach { tool ->
            val name = wording(tool.ar, tool.en)
            val icon = when (tool) {
                BubbleExtraTool.SUMMARIZE -> R.drawable.ic_archive_clipboard
                BubbleExtraTool.EXPAND -> R.drawable.ic_archive_continue
                BubbleExtraTool.REVIEW_CLAIM -> R.drawable.ic_setting_privacy
            }
            buttons += PanelAction(name, icon) { runTool(bot = CustomBotItem(name = name, prompt = tool.prompt)) }
        }
        panelActions(buttons, columns = if (screen().width() >= dp(320)) 3 else 2)
        sectionTitle(wording("بوتاتي والتخصيص", "My bots and settings"))
        panelActions(settings)
        val selectedBots = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()
        if (selectedBots.isNotEmpty()) {
            loadPanel {
                val bots = loadVisibleBots()
                if (capture !== item || panel == null) return@loadPanel
                panelActions(bots.filter { it.id.toString() in selectedBots }.map { bot ->
                    PanelAction(bot.name, R.drawable.ic_bot_group) { runTool(bot = bot) }
                })
            }
        }
    }

    private fun BuiltinBotAction.lensIcon(): Int = when (this) {
        BuiltinBotAction.GRAMMAR -> R.drawable.ic_archive_grammar
        BuiltinBotAction.TRANSLATE -> R.drawable.ic_archive_translate
        BuiltinBotAction.REPHRASE -> R.drawable.ic_output_refresh
        BuiltinBotAction.CHANGE_TONE -> R.drawable.ic_archive_voice
        BuiltinBotAction.ENHANCE_WORDS -> R.drawable.ic_toolbar_decoration
        BuiltinBotAction.ASK_AI -> R.drawable.ic_bot_group
        BuiltinBotAction.TO_EMOJI -> R.drawable.ic_archive_emoji
        BuiltinBotAction.REPLY -> R.drawable.ic_archive_chat
        BuiltinBotAction.PROOFREAD -> R.drawable.ic_ks_auto_check_grammar_filter
        BuiltinBotAction.CONTINUE_WRITING -> R.drawable.ic_archive_continue
    }

    private suspend fun loadVisibleBots(): List<CustomBotItem> = withContext(Dispatchers.IO) {
        val repo = app.bayanRepository
        visibleKeyboardBots(repo.customBots.first(), repo.botGroups.first())
    }

    private suspend fun loadPreviewBots(): List<CustomBotItem> = withContext(Dispatchers.IO) {
        try {
            app.bayanRepository.customBots.first()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun sectionTitle(title: String) {
        body?.addView(textView(title, 13, bold = true).apply {
            setPadding(dp(3), dp(10), dp(3), dp(2))
        })
    }

    /** Unlike text selection, the bot editor needs access to the keyboard. */
    private fun enterBotEditor(): Boolean {
        val view = panel ?: return false
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return false
        val oldFlags = params.flags
        params.flags = params.flags and
            (WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM).inv()
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        if (runCatching { wm.updateViewLayout(view, params) }.isFailure) {
            params.flags = oldFlags
            return false
        }
        botEditorPanel = view
        return true
    }

    private fun leaveBotEditor() {
        val view = botEditorPanel ?: return
        botEditorPanel = null
        runCatching {
            val imm = getSystemService(InputMethodManager::class.java)
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
            val params = view.layoutParams as WindowManager.LayoutParams
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            wm.updateViewLayout(view, params)
        }
    }

    private fun showBotEditor() {
        if (botSaveJob?.isActive == true) {
            notifyUser(wording("جارٍ حفظ البوت", "Saving bot"))
            return
        }
        val activePanel = panel ?: return
        work?.cancel()
        if (!enterBotEditor()) {
            notifyUser(wording("تعذّر فتح محرر البوت.", "Could not open the bot editor."))
            return
        }
        resetBody(wording("إنشاء بوت", "Create bot"))
        fun input(hintText: String, multiline: Boolean): EditText = EditText(this).apply {
            hint = hintText
            contentDescription = hintText
            bindAppearance {
                setTextColor(this@AiBubbleService.textColor)
                setHintTextColor(ColorUtils.setAlphaComponent(this@AiBubbleService.textColor, 150))
                background = shape(cardColor, 12)
            }
            textSize = 15f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
                if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
            gravity = Gravity.TOP or Gravity.START
            minLines = if (multiline) 3 else 1
            maxLines = if (multiline) 6 else 1
            filters = arrayOf(InputFilter.LengthFilter(if (multiline) 8000 else 100))
        }
        val name = input(wording("اسم البوت", "Bot name"), false)
        val prompt = input(wording("تعليمات البوت", "Bot instructions"), true)
        body?.addView(name, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) })
        body?.addView(prompt, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(5), 0, dp(5)) })
        val row = LinearLayout(this)
        val save = button(wording("حفظ وإضافة", "Save and add")) {}
        save.setOnClickListener {
            val botName = name.text.toString().trim()
            val instructions = prompt.text.toString().trim()
            if (botName.isBlank()) { name.error = wording("أدخل اسم البوت", "Enter a bot name"); return@setOnClickListener }
            if (instructions.isBlank()) { prompt.error = wording("أدخل تعليمات البوت", "Enter bot instructions"); return@setOnClickListener }
            if (botSaveJob?.isActive == true) return@setOnClickListener
            save.isEnabled = false
            // Persist the selection even if the panel is closed while the database writes.
            botSaveJob = scope.launch {
                try {
                    val id = app.bayanRepository.saveCustomBot(
                        name = botName, prompt = instructions, iconOption = BotIconOption.BOT_CHAT,
                        isPinnedToToolbar = false
                    )
                    val selected = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()
                    prefs.edit().putStringSet(BubblePreferences.CUSTOM_BOTS, selected + id.toString()).apply()
                    if (panel === activePanel && botEditorPanel === activePanel) {
                        leaveBotEditor()
                        showTools()
                        notifyUser(wording("أُضيف البوت إلى الأدوات", "Bot added to tools"))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    if (panel === activePanel && botEditorPanel === activePanel) {
                        save.isEnabled = true
                        notifyUser(wording("تعذّر حفظ البوت.", "Could not save bot."))
                    }
                }
            }
        }
        row.addView(save, LinearLayout.LayoutParams(0, dp(48), 1f))
        row.addView(button(wording("إلغاء", "Cancel")) {
            leaveBotEditor()
            showTools()
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(6) })
        body?.addView(row)
        name.requestFocus()
        name.post { if (botEditorPanel === activePanel) getSystemService(InputMethodManager::class.java).showSoftInput(name, InputMethodManager.SHOW_IMPLICIT) }
    }

    private fun showBotSelection(preview: Boolean = false) {
        val activePanel = panel ?: return
        val key = if (preview) BubblePreferences.PREVIEW_BOTS else BubblePreferences.CUSTOM_BOTS
        work?.cancel()
        fun render(bots: List<CustomBotItem>?) {
            resetBody(if (preview) wording("بوتات بطاقة المعاينة", "Preview card bots")
                else wording("بوتات أدوات الكتابة", "Writing tool bots"))
            actions(listOf(wording("تم", "Done") to { work?.cancel(); showTools() }))
            when {
                bots == null -> message(wording("جارٍ تحميل البوتات…", "Loading bots…"))
                bots.isEmpty() -> message(wording("أضف بوتًا مخصصًا أو أظهره في تطبيق بيان.", "Add or unhide a custom bot in the Bayan app."))
                else -> {
                    val selected = prefs.getStringSet(key, emptySet()).orEmpty()
                    actions(bots.map { bot ->
                        val id = bot.id.toString()
                        val included = id in selected
                        (if (included) "✓ " else "+ ") + bot.name to {
                            val updated = if (included) selected - id else selected + id
                            prefs.edit().putStringSet(key, updated).apply()
                            render(bots)
                        }
                    })
                }
            }
        }
        render(null)
        loadPanel {
            val bots = if (preview) loadPreviewBots() else loadVisibleBots()
            if (panel === activePanel) render(bots)
        }
    }

    private fun translateInline(source: BubbleCapture) {
        val code = prefs.getString(BubblePreferences.TRANSLATION_TARGET, null)
        val builtin = TargetTranslateLanguage.entries.firstOrNull { it.code == code }
        if (builtin != null) {
            capture = source
            runTool(action = BuiltinBotAction.TRANSLATE, target = builtin)
        } else {
            openPanel(source)
            translatePinnedFromPreview()
        }
    }

    private fun translateFromTools() {
        showLanguages()
    }

    private fun translatePinnedFromPreview() {
        val item = capture ?: return
        val code = prefs.getString(BubblePreferences.TRANSLATION_TARGET, null)
        if (code == null) {
            showLanguages()
            return
        }
        val builtin = TargetTranslateLanguage.entries.firstOrNull { it.code == code }
        if (builtin != null) {
            runTool(action = BuiltinBotAction.TRANSLATE, target = builtin)
            return
        }
        val activePanel = panel ?: return
        work?.cancel()
        loadPanel {
            val language = app.settingsRepository.customTranslationLanguagesFlow.first().firstOrNull { it.code == code }
            if (panel !== activePanel || capture !== item) return@loadPanel
            if (language != null) runTool(action = BuiltinBotAction.TRANSLATE, target = language)
            else {
                prefs.edit().remove(BubblePreferences.TRANSLATION_TARGET).apply()
                showLanguages()
            }
        }
    }

    private fun setAutoTranslate(enabled: Boolean) {
        prefs.edit().putBoolean(BubblePreferences.AUTO_TRANSLATE, enabled).apply()
        updateLensLabel()
    }

    private fun removeOrbit() {
        val menu = orbit ?: return
        orbit = null
        menu.cancel()
        runCatching { wm.removeViewImmediate(menu) }
        bubble?.visibility = View.VISIBLE
    }

    private fun updateOrbitGeometry(frame: Rect) {
        val menu = orbit ?: return
        val handle = bubbleParams ?: return
        val params = menu.layoutParams as? WindowManager.LayoutParams ?: return
        menu.moveAnchor(handle.y - frame.top + handle.height / 2)
        if (params.width == frame.width() && params.height == frame.height() &&
            params.x == frame.left && params.y == frame.top) return
        params.width = frame.width()
        params.height = frame.height()
        params.x = frame.left
        params.y = frame.top
        runCatching { wm.updateViewLayout(menu, params) }
    }

    private fun toggleOrbit() {
        endDrag()
        orbit?.let { it.close(); return }
        val handle = bubbleParams ?: return
        if (locked) return
        closeInline()
        closePanel()
        stopEditorFocusPulse()
        val frame = screen()
        val automatic = prefs.getBoolean(BubblePreferences.AUTO_TRANSLATE, false)
        val menu = AssistantOrbit(this, prefs.getBoolean(BubblePreferences.RIGHT, true),
            handle.y - frame.top + handle.height / 2, handle.height, animationsAllowed(), isAr,
            ::removeOrbit, automatic, translate = {
                if (automatic || !prefs.contains(BubblePreferences.TRANSLATION_TARGET)) {
                    openPanel(null, languagePicker = true)
                } else {
                    setAutoTranslate(true)
                    notifyUser(wording("تم تفعيل الترجمة التلقائية عند الإفلات", "Automatic translation on release is on"))
                }
            }, tools = {
                setAutoTranslate(false)
                openPanel(read { it.captureEditor() })
            }, chat = { showLensChat() },
            accentColor = prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor))
        val params = windowParams(frame.width(), frame.height()).apply {
            x = frame.left
            y = frame.top
            flags = (flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or
                WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
        }
        if (runCatching { wm.addView(menu, params) }.isFailure) return
        orbit = menu
        bubble?.visibility = View.INVISIBLE
        menu.requestFocus()
        menu.open()
    }

    private fun showLanguages(pin: Boolean = false, forAutomaticMode: Boolean = false) {
        val activePanel = panel ?: return
        if (!pin && capture == null) return
        work?.cancel()
        fun showChoices(languages: List<TargetTranslateLanguage>) {
            resetBody(if (forAutomaticMode) wording("لغة الترجمة التلقائية", "Automatic translation language")
                else if (pin) wording("لغة الترجمة الثابتة", "Fixed translation language")
                else wording("لغة الترجمة", "Translation language"))
            actions(listOf(wording("رجوع", "Back") to {
                work?.cancel()
                if (forAutomaticMode) {
                    toggleOrbit()
                } else showTools()
            }))
            val fixed = prefs.getString(BubblePreferences.TRANSLATION_TARGET, null)
            if (pin && !forAutomaticMode) actions(listOf(wording("اسأل في كل مرة", "Ask every time") to {
                prefs.edit().remove(BubblePreferences.TRANSLATION_TARGET).apply()
                setAutoTranslate(false)
                work?.cancel()
                showTools()
            }))
            actions(languages.distinctBy { it.code }.map { language ->
                val mark = if (pin && language.code == fixed) "✓ " else ""
                "$mark${language.flagEmoji} ${wording(language.labelAr, language.labelEn)}" to {
                    if (pin) {
                        prefs.edit().putString(BubblePreferences.TRANSLATION_TARGET, language.code).apply()
                        work?.cancel()
                        if (forAutomaticMode) {
                            setAutoTranslate(true)
                            closePanel()
                            notifyUser(wording("تم تفعيل الترجمة التلقائية عند إفلات العدسة.", "Automatic translation on release is on."))
                        } else showTools()
                    } else runTool(action = BuiltinBotAction.TRANSLATE, target = language)
                }
            })
        }
        showChoices(TargetTranslateLanguage.quickChoices + TargetTranslateLanguage.entries)
        loadPanel {
            val settings = app.settingsRepository
            val config = settings.aiConfigFlow.first()
            val custom = settings.customTranslationLanguagesFlow.first()
            if (panel !== activePanel) return@loadPanel
            showChoices(listOf(config.defaultTargetLanguage) + TargetTranslateLanguage.quickChoices +
                custom + TargetTranslateLanguage.entries)
        }
    }

    private fun runTool(
        action: BuiltinBotAction? = null,
        target: TargetTranslateLanguage? = null,
        bot: CustomBotItem? = null,
        automaticTranslation: Boolean = false
    ) {
        val item = capture ?: return
        if (locked || !connected || !prefs.getBoolean(BubblePreferences.ENABLED, false) || item.text.isBlank()) return
        gradualWork?.cancel()
        closePanel()
        if (!showInline(item, toolLoading = true)) {
            finishToolError(wording("تعذّر عرض النتيجة.", "Could not display the result."), item)
            return
        }
        val currentRequest = app.aiTranslationService.newWritingToolRequest()
        request = currentRequest
        toolWork = scope.launch {
            try {
                val config = app.settingsRepository.aiConfigFlow.first()
                val code = if (automaticTranslation) prefs.getString(BubblePreferences.TRANSLATION_TARGET, null) else null
                val language = if (automaticTranslation) {
                    TargetTranslateLanguage.entries.firstOrNull { it.code == code }
                        ?: code?.let { app.settingsRepository.customTranslationLanguagesFlow.first().firstOrNull { it.code == code } }
                } else target ?: config.defaultTargetLanguage
                if (request !== currentRequest || inlineSource !== item) return@launch
                if (locked || !prefs.getBoolean(BubblePreferences.ENABLED, false)) {
                    closeInline()
                    return@launch
                }
                if (language == null) {
                    if (prefs.getString(BubblePreferences.TRANSLATION_TARGET, null) == code) {
                        prefs.edit().remove(BubblePreferences.TRANSLATION_TARGET).apply()
                    }
                    setAutoTranslate(false)
                    finishToolError(wording("اختر لغة الترجمة التلقائية من قائمة العدسة.", "Choose an automatic translation language in the Lens menu."), item)
                    return@launch
                }
                val result = executeTool(currentRequest, item.text, action, language, bot, config)
                if (request !== currentRequest || inlineSource !== item) return@launch
                request = null
                toolWork = null
                if (result.isBlank() || result.length > MAX_BUBBLE_TEXT) {
                    finishToolError(wording("النتيجة فارغة أو طويلة جدًا.", "The result is empty or too long."), item)
                } else if (bot != null || action == BuiltinBotAction.GRAMMAR || action == BuiltinBotAction.PROOFREAD) {
                    showToolResult(item, result, regenerate = {
                        capture = item
                        runTool(action, language, bot)
                    })
                } else if (action == BuiltinBotAction.TRANSLATE) {
                    showToolResult(item, result, regenerate = {
                        capture = item
                        runTool(action, language, bot)
                    }, comparison = false, translation = true)
                } else showToolResult(item, result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request === currentRequest && inlineSource === item) {
                    finishToolError(wording("تعذّر إكمال العملية. تحقّق من الاتصال وإعدادات المزوّد.", "Could not finish. Check your connection and provider settings."), item)
                }
            }
        }
    }

    private fun finishToolError(message: String, item: BubbleCapture? = null) {
        closeInline()
        if (item != null && connected && !locked && prefs.getBoolean(BubblePreferences.ENABLED, false)) {
            showInline(item)
        }
        notifyUser(message)
    }

    private fun pasteResultGradually(item: BubbleCapture, result: String) {
        val step = item.gradualReplacement(result) ?: run {
            notifyUser(wording("تعذّر لصق النتيجة تدريجيًا. يمكنك نسخها.", "Could not paste gradually. You can copy the result."))
            return
        }
        gradualWork?.cancel()
        closeInline()
        closePanel()
        gradualWork = scope.launch {
            val config = app.settingsRepository.gradualPasteConfigFlow.first()
            val finished = GradualPasteEngine.stream(result, config) { chunk ->
                val undo = runCatching { root()?.let { step(it, chunk) } }.getOrNull()
                    ?: return@stream false
                undoLastApply = undo
                true
            }
            if (!finished) notifyUser(wording("تغيّر الحقل. توقف اللصق التدريجي.", "The field changed. Gradual paste stopped."))
        }
    }

    private fun showToolResult(
        item: BubbleCapture, result: String, regenerate: (() -> Unit)? = null,
        comparison: Boolean = regenerate != null, translation: Boolean = false
    ) {
        closeInline()
        val frame = screen()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        val card = object : LinearLayout(this) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    if ((layoutParams as? WindowManager.LayoutParams)?.flags?.and(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0) closeInline()
                    return true
                }
                return super.dispatchTouchEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = content.layoutDirection
            bindAppearance { background = shape(cardColor, 14) }
            clipToOutline = true
        }
        val textScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            addView(content, FrameLayout.LayoutParams(-1, -2))
        }
        fun applyResult() {
            gradualWork?.cancel()
            val undo = runCatching { root()?.let { item.applyWithUndo(it, result) } }.getOrNull()
            if (undo != null) {
                undoLastApply = undo
                closeInline()
                closePanel()
            } else notifyUser(wording("تغيّر الحقل. يمكنك نسخ النتيجة.", "The field changed. You can copy the result."))
        }
        fun addText(value: CharSequence): SelectableTextView {
            val selectable = SelectableTextView(this).apply {
                textSize = 16f
                bindAppearance {
                    setTextColor(this@AiBubbleService.textColor)
                    refreshDiffColors(this)
                }
                gravity = Gravity.CENTER
                text = value
                enableTextSelection(this, item.packageName)
                enableWebLinks(this)
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                setPadding(dp(8), dp(5), dp(8), dp(5))
            }
            content.addView(selectable, LinearLayout.LayoutParams(-1, -2))
            addSelectionActions(content, selectable, item.packageName)
            return selectable
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = content.layoutDirection
        }
        fun addControl(icon: Int, description: String, action: () -> Unit) {
            controls.addView(ImageButton(this).apply {
                setImageResource(icon)
                bindAppearance { setColorFilter(lensActionTint(icon, dark, this@AiBubbleService.textColor)) }
                setBackgroundColor(Color.TRANSPARENT)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                contentDescription = description
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        if (item.canApply) addControl(com.example.R.drawable.ic_bubble_apply, wording("تطبيق", "Apply"), ::applyResult)
        if (regenerate != null) addControl(com.example.R.drawable.ic_output_refresh, wording("إعادة إنشاء", "Regenerate"), regenerate)
        if (!translation) addControl(com.example.R.drawable.ic_archive_copy, wording("نسخ", "Copy")) { copy(result, item.packageName) }
        if (comparison && regenerate != null && item.canApply) {
            addControl(com.example.R.drawable.ic_bubble_gradual, wording("لصق تدريجي", "Gradual paste")) {
                pasteResultGradually(item, result)
            }
        }
        card.addView(textScroll, LinearLayout.LayoutParams(-1, -2))
        val divider = lensCardDivider()
        card.addView(divider, LinearLayout.LayoutParams(0, dp(1).coerceAtLeast(1)))
        val actionScroll = centeredLensActions(controls)
        card.addView(actionScroll, LinearLayout.LayoutParams(-1, dp(48)))
        if (translation) {
            fun section(title: String, copyLabel: String, value: String, original: Boolean) {
                val header = LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(textView(title, 14, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
                }
                content.addView(header, LinearLayout.LayoutParams(-1, -2))
                val text = addText(value)
                fun icon(description: String, icon: Int, tint: () -> Int, action: () -> Unit) {
                    header.addView(ImageButton(this).apply {
                        setImageResource(icon)
                        bindAppearance { imageTintList = android.content.res.ColorStateList.valueOf(tint()) }
                        setBackgroundColor(Color.TRANSPARENT)
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        contentDescription = description
                        setOnClickListener { action() }
                    }, LinearLayout.LayoutParams(dp(48), dp(48)))
                }
                icon(wording("تحديد $title", "Select $title"), R.drawable.ic_toolbar_edit_text_mode,
                    { this@AiBubbleService.textColor }) { beginTextSelection(text) }
                icon(copyLabel, R.drawable.ic_archive_copy,
                    { if (original) (if (dark) 0xFF90CAFF else 0xFF125496).toInt()
                      else (if (dark) 0xFF6DE5ED else 0xFF006572).toInt() }) {
                    copy(value, item.packageName, original)
                }
            }
            section(wording("الترجمة", "Translation"), wording("نسخ الترجمة", "Copy translation"), result, false)
            content.addView(View(this).apply {
                tag = "translation_section_divider"
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                bindAppearance { setBackgroundColor(ColorUtils.setAlphaComponent(this@AiBubbleService.textColor, 80)) }
            }, LinearLayout.LayoutParams(-1, dp(1).coerceAtLeast(1)).apply {
                setMargins(dp(8), dp(8), dp(8), dp(8))
            })
            section(wording("النص الأصلي", "Original text"), wording("نسخ الأصل", "Copy original"), item.text, true)
        } else if (!comparison) {
            addText(result)
        } else {
            // Bound the keyboard's quadratic word diff before running it on the overlay thread.
            val segments = if (item.text.length.toLong() * result.length <= 4_000_000) {
                WordDiffUtil.computeWordDiff(item.text, result)
            } else if (item.text == result) {
                listOf(DiffSegment(result, DiffKind.UNCHANGED))
            } else {
                listOf(DiffSegment(item.text, DiffKind.WRONG_REMOVED), DiffSegment(result, DiffKind.CORRECTED_ADDED))
            }
            fun line(omit: DiffKind, highlight: DiffKind, prefix: String = "") =
                SpannableStringBuilder(prefix).apply {
                    segments.filter { it.kind != omit }.forEach { segment ->
                        val start = length
                        append(segment.text)
                        if (segment.kind == highlight && length > start) {
                            setSpan(BubbleDiffSpan(highlight, diffColor(highlight)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                }
            addText(line(DiffKind.WRONG_REMOVED, DiffKind.CORRECTED_ADDED))
            addText(line(DiffKind.CORRECTED_ADDED, DiffKind.WRONG_REMOVED, wording("الأصلي: ", "Original: ")))
        }
        val maxWidth = minOf(dp(360), frame.width().coerceAtLeast(1))
        val maxHeight = minOf(dp(360), frame.height().coerceAtLeast(1))
        val heightSpec = View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST)
        card.measure(View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST), heightSpec)
        val width = card.measuredWidth.coerceIn(minOf(dp(220), maxWidth), maxWidth)
        // Reserve the footer before sizing the scrollable text at its displayed width.
        val footerHeight = minOf(dp(48), maxHeight - 1).coerceAtLeast(0)
        actionScroll.layoutParams.height = footerHeight
        val dividerHeight = minOf(dp(1).coerceAtLeast(1), (maxHeight - footerHeight - 1).coerceAtLeast(0))
        divider.layoutParams.width = width
        divider.layoutParams.height = dividerHeight
        textScroll.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(maxHeight - footerHeight - dividerHeight, View.MeasureSpec.AT_MOST))
        textScroll.layoutParams.height = textScroll.measuredHeight
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), heightSpec)
        val height = card.measuredHeight.coerceIn(1, maxHeight)
        val params = windowParams(width, height).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            x = item.boundsInScreen.left.coerceIn(frame.left, (frame.right - width).coerceAtLeast(frame.left))
            y = item.boundsInScreen.top.coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
        }
        if (runCatching { wm.addView(card, params) }.isFailure) {
            finishToolError(wording("تعذّر عرض النتيجة.", "Could not display the result."), item)
            return
        }
        inlineView = card
        inlineSource = item
        state = OverlayState.RESULT_INLINE
        handler.postDelayed(expireInline, 120_000)
    }

    private fun loadPanel(load: suspend () -> Unit) {
        work = scope.launch {
            try {
                load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (panel != null) {
                    closePanel()
                    finishToolError(wording("تعذّر تحميل إعدادات الأدوات.", "Could not load tool settings."))
                }
            }
        }
    }

    private fun showError(error: String) {
        resetBody(wording("أدوات الكتابة", "Writing tools"))
        message(error)
        actions(listOf(wording("رجوع", "Back") to { showTools() }))
    }

    private fun copy(value: String, sourcePackage: String, original: Boolean = false): Boolean {
        if (locked || value.isBlank()) return false
        val clip = ClipData.newPlainText(wording("فقاعة بيان", "Bayan Bubble"), value)
        // Let the bubble handle history once, using the actual source application's privacy settings.
        clip.description.extras = PersistableBundle().apply {
            putBoolean(BUBBLE_CLIP_KEY, true)
        }
        val copied = runCatching { getSystemService(ClipboardManager::class.java).setPrimaryClip(clip) }.isSuccess
        if (!copied) notifyUser(wording("تعذّر النسخ", "Could not copy"))
        else {
            saveCopiedText(value, sourcePackage)
            if (original) notifyUser(wording("نُسخ النص الأصلي. يمكنك لصقه الآن.", "Original copied. You can paste it now."))
            else if (Build.VERSION.SDK_INT < 33) notifyUser(wording("تم النسخ", "Copied"))
        }
        return copied
    }

    internal fun saveCopiedText(value: String, sourcePackage: String): Job = app.applicationScope.launch {
        try {
            val settings = app.settingsRepository
            if (!settings.sizeConfigFlow.first().incognitoMode &&
                sourcePackage !in settings.clipboardPrivacyFlow.first().excludedEditors
            ) app.bayanRepository.captureClipboardText(value)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The system clipboard is already updated even if history could not be saved.
        }
    }

    private fun notifyUser(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun message(text: String) {
        body?.addView(textView(text, 14).apply { setPadding(0, dp(8), 0, dp(5)) })
    }

    private fun preview(item: BubbleCapture, title: String) {
        message(title)
        val container = body ?: return
        val selectable = SelectableTextView(this).apply {
            text = item.text
            textSize = 16f
            bindAppearance {
                setTextColor(this@AiBubbleService.textColor)
                background = shape(cardColor, 14)
            }
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            enableTextSelection(this, item.packageName) { panel }
            enableWebLinks(this)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setPadding(dp(12), dp(10), dp(12), dp(10))
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { maxLines = if (maxLines == 2) Int.MAX_VALUE else 2 }
        }
        container.addView(selectable, LinearLayout.LayoutParams(-1, -2))
        addSelectionActions(container, selectable, item.packageName) { panel }
    }

    private data class PanelAction(val title: String, val icon: Int?, val click: () -> Unit)

    private fun actions(items: List<Pair<String, () -> Unit>>, columns: Int = 2) =
        panelActions(items.map { (title, click) -> PanelAction(title, null, click) }, columns)

    private fun panelActions(items: List<PanelAction>, columns: Int = 2) {
        val content = body ?: return
        items.chunked(columns).forEach { group ->
            val row = LinearLayout(this)
            group.forEach { (title, icon, click) ->
                row.addView(button(title, click).apply {
                    textSize = if (columns > 2) 12f else 13f
                    maxLines = 2
                    if (icon != null) {
                        addButtonIcon(icon, size = 20, above = true)
                        minHeight = dp(64)
                    }
                }, LinearLayout.LayoutParams(0, if (icon == null) dp(48) else -1, 1f).apply {
                    setMargins(dp(3), dp(3), dp(3), dp(2))
                })
            }
            repeat(columns - group.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f)) }
            content.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun Button.addButtonIcon(icon: Int, size: Int, above: Boolean = false, selected: Boolean = false) {
        val glyph = ContextCompat.getDrawable(this@AiBubbleService, icon)?.mutate() ?: return
        glyph.setBounds(0, 0, dp(size), dp(size))
        compoundDrawablePadding = dp(if (above) 3 else 8)
        if (above) setCompoundDrawablesRelative(null, glyph, null, null)
        else setCompoundDrawablesRelative(glyph, null, null, null)
        bindAppearance {
            val color = this@AiBubbleService.textColor
            setTextColor(color)
            glyph.setTint(color)
            background = shape(cardColor, 14, if (selected) 0xFF4285F4.toInt() else null)
        }
    }

    private fun button(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        bindAppearance {
            setTextColor(this@AiBubbleService.textColor)
            background = shape(cardColor, 14)
        }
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
        bindAppearance { setTextColor(this@AiBubbleService.textColor) }
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
}
