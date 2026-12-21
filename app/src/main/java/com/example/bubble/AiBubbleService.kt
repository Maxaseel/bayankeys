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
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Canvas
import android.graphics.Paint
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
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem
import com.example.data.model.TargetTranslateLanguage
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

private const val DOCKED_HANDLE_WIDTH_DP = 10
private const val DOCKED_HANDLE_CORNER_DP = 8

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
    private var touchingBubble = false
    private enum class OverlayState { DOCKED, DRAG_LENS, LOADING_INLINE, RESULT_INLINE }
    private var state = OverlayState.DOCKED
    private val draggingBubble get() = state == OverlayState.DRAG_LENS
    private var dragLens: TextView? = null
    private var inlineView: View? = null
    private var inlineSource: BubbleCapture? = null
    private var revealInline: Runnable? = null
    private var shimmer: ValueAnimator? = null
    private var dragMode = BubbleDragMode.LENS
    private var dragX = 0
    private var dragY = 0
    private var pulse: ObjectAnimator? = null
    private var focusPulse: ObjectAnimator? = null
    private var dockAnimation: ValueAnimator? = null
    private var savingDock = false
    private var insideEditor = false
    private val checkEditorFocus = Runnable {
        val focused = runCatching { root()?.hasFocusedBubbleEditor() == true }.getOrDefault(false)
        val entering = focused && !insideEditor
        insideEditor = focused
        if (entering && !touchingBubble && !draggingBubble && panel == null && state == OverlayState.DOCKED) {
            startEditorFocusPulse()
        } else if (!focused) stopEditorFocusPulse()
    }
    private val detectDragMode = Runnable {
        if (draggingBubble) {
            val params = dragLens?.layoutParams as? WindowManager.LayoutParams
            dragMode = runCatching {
                params?.let {
                    val x = it.x + it.width / 2
                    val y = it.y + it.height / 2
                    targetAt(x, y)?.root?.dragModeAt(x, y)
                }
            }.getOrNull() ?: BubbleDragMode.LENS
            stopRecognitionPulse()
            updateLensLabel()
        }
    }
    private var lastFrame: Rect? = null
    private var legacyInsets: WindowInsets? = null
    private val updateGeometry = Runnable { styleBubble() }
    private var capture: BubbleCapture? = null
    private var work: Job? = null
    private var toolWork: Job? = null
    private var ocrWork: Job? = null
    private val expireInline = Runnable { closeInline() }
    private var request: AiTranslationService.WritingToolRequest? = null
    private var connected = false
    private var languageObserver: Job? = null

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (!savingDock) refreshBubble()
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
        endDrag()
        closeInline()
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
        val source = capture ?: inlineSource
        if (source != null && (windows.none { it.id == source.windowId } ||
                (source.canApply && focusedApplication()?.id != source.windowId)
            )) {
            closeInline()
            closePanel()
        }
        val windowChanged = event?.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        if (bubble == null) refreshBubble()
        else if (windowChanged) scheduleGeometryUpdate()
        if (bubble != null && (windowChanged || event?.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED)) {
            handler.removeCallbacks(checkEditorFocus)
            handler.postDelayed(checkEditorFocus, 70)
        }
    }

    override fun onInterrupt() {
        endDrag()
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
        val tabWidth = dockedHandleWidth(frame)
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
            setOnClickListener { if (inlineView != null) closeInline() else if (panel == null) openPanel(read { it.captureEditor() }) else closePanel() }
            setOnTouchListener(makeDragListener())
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
        val right = prefs.getBoolean(BubblePreferences.RIGHT, true)
        view.text = ""
        view.contentDescription = wording("أدوات الكتابة بالذكاء الاصطناعي", "AI writing tools")
        val rounded = dp(DOCKED_HANDLE_CORNER_DP).toFloat()
        val left = if (right) rounded else 0f
        val outerRight = if (right) 0f else rounded
        view.background = GradientDrawable().apply {
            setColor(color)
            cornerRadii = floatArrayOf(left, left, outerRight, outerRight, outerRight, outerRight, left, left)
        }
        view.alpha = opacity / 100f
        val frame = screen()
        val size = fitBubbleSize(dp(BubblePreferences.size(prefs)), frame)
        val width = dockedHandleWidth(frame)
        val x = if (right) frame.right - width else frame.left
        val y = bubbleDockY(frame, size, prefs.getFloat(BubblePreferences.POSITION, .44f))
        val geometryChanged = params.width != width || params.height != size || frame != lastFrame
        if (dockAnimation?.isRunning == true && !geometryChanged) return
        if (geometryChanged || params.x != x || params.y != y) {
            dockAnimation?.cancel()
            lastFrame = frame
            params.width = width
            params.height = size
            move(params, x, y)
        }
    }

    private fun dockedHandleWidth(frame: Rect): Int =
        minOf(dp(DOCKED_HANDLE_WIDTH_DP), frame.width().coerceAtLeast(1))

    private fun makeDragListener(): View.OnTouchListener {
        val dragThreshold = dp(1).coerceAtLeast(1)
        var downX = 0f
        var downY = 0f
        var pointer = MotionEvent.INVALID_POINTER_ID
        return View.OnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dockAnimation?.end()
                    touchingBubble = true
                    stopEditorFocusPulse()
                    downX = event.rawX
                    downY = event.rawY
                    dragMode = BubbleDragMode.LENS
                    pointer = event.getPointerId(0)
                }
                MotionEvent.ACTION_MOVE -> if (event.getPointerId(0) == pointer) {
                    if (!draggingBubble && hypot(event.rawX - downX, event.rawY - downY) >= dragThreshold) {
                        closeInline()
                        closePanel()
                        startDrag(event.rawX.toInt(), event.rawY.toInt())
                    }
                    if (draggingBubble) {
                        placeDragIndicator(event.rawX.toInt(), event.rawY.toInt())
                        handler.removeCallbacks(detectDragMode)
                        handler.postDelayed(detectDragMode, 120)
                        startRecognitionPulse()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    touchingBubble = false
                    if (draggingBubble && event.getPointerId(0) == pointer) {
                        placeDragIndicator(event.rawX.toInt(), event.rawY.toInt())
                        endDrag()
                        snapToEdge(dragX, dragY)
                        inspectDrop(dragX, dragY)
                    } else if (event.getPointerId(0) == pointer) v.performClick()
                    pointer = MotionEvent.INVALID_POINTER_ID
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                    pointer = MotionEvent.INVALID_POINTER_ID
                    touchingBubble = false
                    val wasDragging = draggingBubble
                    endDrag()
                    // Cancellation may lack valid event coordinates; use the last displayed lens center.
                    if (wasDragging) snapToEdge(dragX, dragY)
                }
            }
            true
        }
    }

    private fun startDrag(x: Int, y: Int) {
        val size = fitBubbleSize(dp(38), screen())
        val params = windowParams(size, size).apply { flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE }
        val color = prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor)
        val view = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 20f
            background = shape(color, 20)
            setTextColor(if (ColorUtils.calculateLuminance(color) > .46) Color.BLACK else Color.WHITE)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val origin = lensOrigin(params, x, y)
        params.x = origin.first
        params.y = origin.second
        if (runCatching { wm.addView(view, params) }.isSuccess) {
            dragLens = view
            state = OverlayState.DRAG_LENS
            updateLensLabel()
        }
    }

    private fun lensOrigin(params: WindowManager.LayoutParams, x: Int, y: Int): Pair<Int, Int> {
        val frame = screen()
        val above = y - dp(18) - params.height
        val offsetY = if (above >= frame.top) above else y + dp(18)
        return (x - params.width / 2).coerceIn(frame.left, (frame.right - params.width).coerceAtLeast(frame.left)) to
            offsetY.coerceIn(frame.top, (frame.bottom - params.height).coerceAtLeast(frame.top))
    }

    private fun placeDragIndicator(x: Int, y: Int) {
        val view = dragLens ?: return
        val params = view.layoutParams as WindowManager.LayoutParams
        val (left, top) = lensOrigin(params, x, y)
        params.x = left
        params.y = top
        dragX = left + params.width / 2
        dragY = top + params.height / 2
        runCatching { wm.updateViewLayout(view, params) }
    }

    private fun updateLensLabel() {
        dragLens?.text = when (dragMode) {
            BubbleDragMode.EDITOR -> "⌕|"
            BubbleDragMode.LENS -> "⌕"
            BubbleDragMode.BLOCKED -> "–"
        }
    }

    private fun endDrag() {
        stopDragAnalysis()
        dragLens?.let { runCatching { wm.removeViewImmediate(it) } }
        dragLens = null
        if (draggingBubble) state = OverlayState.DOCKED
    }

    private fun snapToEdge(centerX: Int, centerY: Int) {
        val params = bubbleParams ?: return
        val frame = screen()
        val snap = bubbleSnap(frame, params.width, params.height, centerX, centerY)
        val travel = (frame.height() - params.height).coerceAtLeast(1)
        dockAnimation?.cancel()
        savingDock = true
        try {
            prefs.edit().putBoolean(BubblePreferences.RIGHT, snap.right)
                .putFloat(BubblePreferences.POSITION, (snap.y - frame.top).toFloat() / travel).apply()
        } finally {
            savingDock = false
        }
        if (!animationsAllowed() || snap.startX == snap.targetX) {
            styleBubble()
            return
        }
        // Set the new edge styling without redocking during setup, then animate X only.
        val animator = ValueAnimator.ofInt(snap.startX, snap.targetX).apply {
            duration = 140
            addUpdateListener { move(params, it.animatedValue as Int, snap.y, frame) }
        }
        dockAnimation = animator
        move(params, snap.startX, snap.y, frame)
        animator.start()
        styleBubble()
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
        val view = dragLens ?: return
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
        dragLens?.alpha = prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity).coerceIn(40, 100) / 100f
    }

    private fun stopDragAnalysis() {
        handler.removeCallbacks(detectDragMode)
        stopRecognitionPulse()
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
        return bubbleWindowAt(windows, packageName, x, y)
    }

    private fun inspectDrop(x: Int, y: Int) {
        val target = runCatching { targetAt(x, y) }.getOrNull()
        when (val hit = runCatching { target?.root?.bubbleHitAt(x, y) }.getOrNull()) {
            is BubbleHit.Text -> showInline(hit.capture)
            BubbleHit.Empty -> if (target != null && Build.VERSION.SDK_INT >= 30) {
                startLocalOcr(target, x, y)
            } else showNoReadableText()
            else -> showNoReadableText()
        }
    }

    @androidx.annotation.RequiresApi(30)
    private fun startLocalOcr(target: BubbleWindowTarget, x: Int, y: Int) {
        val crop = Rect(x - dp(136), y - dp(54), x + dp(136), y + dp(54))
        if (!crop.intersect(target.bounds) || !crop.intersect(screen()) ||
            !canReadOcrCrop(target, crop, x, y)
        ) {
            showNoReadableText()
            return
        }
        val placeholder = target.root.ocrBubbleCapture(crop, wording("جارٍ قراءة النص", "Reading text")) ?: return
        if (!showInline(placeholder, toolLoading = true, avoidTarget = Build.VERSION.SDK_INT < 34)) {
            showNoReadableText()
            return
        }
        val displayBounds = Rect(wm.currentWindowMetrics.bounds)
        // Wait one frame for the lens removal to reach the compositor and recheck the crop.
        ocrWork = scope.launch {
            kotlinx.coroutines.delay(32)
            val recognized = try {
                if (canReadOcrCrop(target, crop, x, y)) BubbleOcr(this@AiBubbleService)
                    .read(target.id, crop, target.bounds, displayBounds) else null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            } catch (_: LinkageError) {
                null
            }
            if (inlineSource !== placeholder) return@launch
            ocrWork = null
            val fresh = runCatching { targetAt(x, y) }.getOrNull()
            val result = if (recognized != null && fresh?.id == target.id && canReadOcrCrop(fresh, crop, x, y)) {
                fresh.root.ocrBubbleCapture(crop, recognized)
            } else null
            if (result != null) showInline(result, alreadyLoaded = true)
            else {
                closeInline()
                showNoReadableText()
            }
        }
    }

    private fun canReadOcrCrop(target: BubbleWindowTarget, crop: Rect, x: Int, y: Int): Boolean = runCatching {
        val fresh = targetAt(x, y) ?: return@runCatching false
        if (fresh.id != target.id || fresh.bounds != target.bounds || !fresh.root.canOcrBubbleArea(crop)) {
            return@runCatching false
        }
        // Display screenshots on API 30–33 include composited windows. Never OCR a
        // crop that overlaps another window above the approved application.
        Build.VERSION.SDK_INT >= 34 || windows.none { window ->
            window.id != target.id && window.layer > fresh.layer &&
                Rect.intersects(Rect().also(window::getBoundsInScreen), crop)
        }
    }.getOrDefault(false)

    private fun showNoReadableText() =
        notifyUser(wording("لا يوجد نص قابل للقراءة هنا.", "No readable text here."))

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
        dockAnimation?.cancel()
        dockAnimation = null
        handler.removeCallbacks(checkEditorFocus)
        insideEditor = false
        stopEditorFocusPulse()
        endDrag()
        closeInline()
        closePanel()
        bubble?.let { runCatching { wm.removeViewImmediate(it) } }
        bubble = null
        bubbleParams = null
        touchingBubble = false
        lastFrame = null
        legacyInsets = null
        handler.removeCallbacks(updateGeometry)
    }

    private fun showInline(
        source: BubbleCapture,
        toolLoading: Boolean = false,
        alreadyLoaded: Boolean = false,
        avoidTarget: Boolean = false
    ): Boolean {
        closeInline()
        val frame = screen()
        val target = source.boundsInScreen
        val multiline = source.text.contains('\n') || source.text.length > 75
        val width = target.width().coerceAtLeast(dp(72)).coerceAtMost(frame.width().coerceAtLeast(1))
        val height = (if (multiline) target.height().coerceIn(dp(60), dp(160)) else dp(36))
            .coerceAtMost(frame.height().coerceAtLeast(1))
        val params = windowParams(width, height).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            x = target.left.coerceIn(frame.left, (frame.right - width).coerceAtLeast(frame.left))
            // Legacy display capture includes our loading surface. Keep it next to the crop.
            y = if (avoidTarget) bubbleLoadingY(frame, target, height) ?: return false
            else target.top.coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
        }
        val view = InlineResultView(this).apply {
            background = shape(cardColor, if (multiline) 14 else 50)
            clipToOutline = true
            setTextColor(this@AiBubbleService.textColor)
            setPadding(dp(10), dp(3), dp(10), dp(3))
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            maxLines = if (multiline) 4 else 1
            ellipsize = TextUtils.TruncateAt.END
            contentDescription = if (toolLoading) wording("جارٍ تجهيز النتيجة، اضغط للإلغاء", "Preparing the result, tap to cancel")
            else wording("جارٍ قراءة النص", "Reading text")
            if (toolLoading) text = wording("جارٍ التحميل… ✕", "Loading… ✕")
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) { closeInline(); true } else false
            }
            setOnClickListener {
                if (toolLoading) closeInline()
                else if (state == OverlayState.RESULT_INLINE) openPanel(source)
            }
        }
        if (runCatching { wm.addView(view, params) }.isFailure) return false
        inlineView = view
        inlineSource = source
        state = OverlayState.LOADING_INLINE
        val reveal = Runnable {
            if (inlineView === view) {
                shimmer?.cancel()
                shimmer = null
                view.shimmerPosition = -1f
                view.text = source.text
                view.contentDescription = null
                state = OverlayState.RESULT_INLINE
                revealInline = null
            }
        }
        if (!toolLoading) revealInline = reveal
        handler.postDelayed(expireInline, 120_000)
        if (alreadyLoaded) reveal.run()
        else if (animationsAllowed()) {
            shimmer = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = if (toolLoading) 360 else 180
                if (toolLoading) repeatCount = ValueAnimator.INFINITE
                addUpdateListener { view.shimmerPosition = it.animatedValue as Float }
                start()
            }
            if (!toolLoading) handler.postDelayed(reveal, 180)
        } else if (!toolLoading) handler.post(reveal)
        return true
    }

    private fun closeInline() {
        handler.removeCallbacks(expireInline)
        ocrWork?.cancel()
        ocrWork = null
        request?.cancel()
        request = null
        toolWork?.cancel()
        toolWork = null
        revealInline?.let(handler::removeCallbacks)
        revealInline = null
        shimmer?.cancel()
        shimmer = null
        inlineView?.let { runCatching { wm.removeViewImmediate(it) } }
        inlineView = null
        inlineSource = null
        if (state == OverlayState.LOADING_INLINE || state == OverlayState.RESULT_INLINE) state = OverlayState.DOCKED
    }

    private class InlineResultView(context: Context) : TextView(context) {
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

    private fun openPanel(source: BubbleCapture?, lensMiss: Boolean = false) {
        stopEditorFocusPulse()
        endDrag()
        closeInline()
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
        styleBubble()
        handler.postDelayed(expire, 120_000)
        showTools(lensMiss)
    }

    private fun closePanel() {
        handler.removeCallbacks(expire)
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
            notifyUser(wording("اسحب الفقاعة ثم أفلتها فوق النص", "Drag the bubble and release over text"))
        }))
        if (item == null) return

        val selected = prefs.getStringSet(BubblePreferences.TOOLS, BubblePreferences.defaultTools).orEmpty()
        val buttons = BuiltinBotAction.entries.filter { it.id in selected }.map { action ->
            val name = wording(action.labelAr, action.labelEn)
            name to {
                runTool(action = action)
            }
        }.toMutableList()
        if (BuiltinBotAction.TRANSLATE.id in selected) {
            buttons += wording("لغة أخرى", "Other language") to { showLanguages() }
        }
        BubbleExtraTool.entries.filter { it.id in selected }.forEach { tool ->
            val name = wording(tool.ar, tool.en)
            buttons += name to { runTool(bot = CustomBotItem(name = name, prompt = tool.prompt)) }
        }
        actions(buttons)
        val selectedBots = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()
        if (selectedBots.isNotEmpty()) {
            loadPanel {
                val repo = app.bayanRepository
                val bots = visibleKeyboardBots(repo.customBots.first(), repo.botGroups.first())
                if (capture !== item || panel == null) return@loadPanel
                actions(bots.filter { it.id.toString() in selectedBots }.map { bot ->
                    bot.name to { runTool(bot = bot) }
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
                    runTool(action = BuiltinBotAction.TRANSLATE, target = language)
                }
            })
        }
    }

    private fun isCurrent(item: BubbleCapture): Boolean =
        item.text.isNotBlank() && runCatching {
            val bounds = item.boundsInScreen
            val at = targetAt(bounds.centerX(), bounds.centerY())?.root
            (at ?: root())?.let(item::isCurrentSource) == true
        }.getOrDefault(false)

    private fun runTool(
        action: BuiltinBotAction? = null,
        target: TargetTranslateLanguage? = null,
        bot: CustomBotItem? = null
    ) {
        val item = capture ?: return
        closePanel()
        if (!isCurrent(item)) {
            closeInline()
            notifyUser(wording("لم يعد النص متاحًا.", "The source text is no longer available."))
            return
        }
        if (!showInline(item, toolLoading = true)) return
        val currentRequest = app.aiTranslationService.newWritingToolRequest()
        request = currentRequest
        toolWork = scope.launch {
            try {
                val config = app.settingsRepository.aiConfigFlow.first()
                if (request !== currentRequest || inlineSource !== item) return@launch
                if (!isCurrent(item)) {
                    finishToolError(wording("لم يعد النص متاحًا.", "The source text is no longer available."))
                    return@launch
                }
                val result = if (bot != null) currentRequest.run(item.text, bot, config)
                else currentRequest.run(item.text, checkNotNull(action), target ?: config.defaultTargetLanguage, config)
                if (request !== currentRequest || inlineSource !== item) return@launch
                request = null
                toolWork = null
                if (result.isBlank() || result.length > MAX_BUBBLE_TEXT) {
                    finishToolError(wording("النتيجة فارغة أو طويلة جدًا.", "The result is empty or too long."))
                } else showToolResult(item, result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (request === currentRequest && inlineSource === item) {
                    finishToolError(wording("تعذّر إكمال العملية. تحقّق من الاتصال وإعدادات المزوّد.", "Could not finish. Check your connection and provider settings."))
                }
            }
        }
    }

    private fun finishToolError(message: String) {
        closeInline()
        notifyUser(message)
    }

    private fun showToolResult(item: BubbleCapture, result: String) {
        closeInline()
        val frame = screen()
        val width = item.boundsInScreen.width().coerceAtLeast(dp(240)).coerceAtMost(frame.width().coerceAtLeast(1))
        val height = minOf(dp(200), frame.height().coerceAtLeast(1))
        val params = windowParams(width, height).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            x = item.boundsInScreen.left.coerceIn(frame.left, (frame.right - width).coerceAtLeast(frame.left))
            y = item.boundsInScreen.top.coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        val card = object : ScrollView(this) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                    closeInline()
                    return true
                }
                return super.dispatchTouchEvent(event)
            }
        }.apply {
            background = shape(cardColor, 14)
            clipToOutline = true
            addView(content)
        }
        val controls = LinearLayout(this)
        fun addControl(view: View) {
            controls.addView(view, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addControl(button(wording("نسخ", "Copy")) { copy(result) })
        if (item.canApply) {
            var undo: ((AccessibilityNodeInfo) -> Boolean)? = null
            val undoButton = button(wording("تراجع", "Undo")) {
                val restored = runCatching { root()?.let { undo?.invoke(it) } == true }.getOrDefault(false)
                if (restored) closeInline()
                else notifyUser(wording("تغيّر الحقل؛ تعذّر التراجع.", "The field changed; could not undo."))
            }.apply { isEnabled = false }
            val applyButton = button(wording("تطبيق", "Apply")) {}.apply {
                setOnClickListener {
                    undo = runCatching { root()?.let { item.applyWithUndo(it, result) } }.getOrNull()
                    if (undo != null) {
                        isEnabled = false
                        undoButton.isEnabled = true
                    } else notifyUser(wording("تغيّر الحقل. يمكنك نسخ النتيجة.", "The field changed. You can copy the result."))
                }
            }
            addControl(applyButton)
            addControl(undoButton)
        }
        content.addView(controls)
        content.addView(textView(result, 16).apply {
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setPadding(dp(8), dp(5), dp(8), dp(5))
        })
        if (runCatching { wm.addView(card, params) }.isFailure) return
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
