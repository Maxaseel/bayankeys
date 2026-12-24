package com.example.bubble

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.animation.doOnEnd
import androidx.core.graphics.ColorUtils
import com.example.R
import kotlin.math.roundToInt

/** One transparent overlay; only child transforms and drawing change during animation. */
internal class AssistantOrbit(
    context: Context, private val right: Boolean, private var anchorY: Int,
    private val diameter: Int, private val animateMotion: Boolean, ar: Boolean,
    private val dismiss: () -> Unit, automatic: Boolean, translate: () -> Unit, tools: () -> Unit, chat: () -> Unit,
    accentColor: Int = BubblePreferences.defaultColor
) : FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private fun dp(n: Int) = (n * density).roundToInt()
    private var accent = accentColor
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var animator: ValueAnimator? = null
    private var closing = false
    private var progress = 0f
    fun setAccentColor(color: Int) {
        if (accent == color) return
        accent = color
        nodes.forEach { node ->
            val icon = node.getChildAt(0) as ImageView
            icon.imageTintList = ColorStateList.valueOf(accent)
            (icon.background as GradientDrawable).apply {
                setStroke(dp(2), accent)
                setColor(if (node.isSelected) ColorUtils.blendARGB(accent, Color.BLACK, .75f) else 0xF51B201E.toInt())
            }
        }
        invalidate()
    }
    fun moveAnchor(y: Int) {
        if (anchorY != y) {
            anchorY = y
            requestLayout()
        }
    }
    private val face = ImageView(context).apply {
        setImageResource(R.drawable.bubble_emblem)
        contentDescription = if (ar) "إغلاق القائمة" else "Close menu"
        setOnClickListener { close() }
    }
    private val nodes = listOf(
        node(if (ar) "ترجمة فقط" else "Translate only", R.drawable.ic_archive_translate, translate, automatic),
        node(if (ar) "الوضع الافتراضي" else "Default mode", R.drawable.ic_lens_tools, tools, !automatic),
        node(if (ar) "الدردشة العائمة" else "Floating chat", R.drawable.ic_assistant_chat, chat)
    )
    private fun node(label: String, icon: Int, action: () -> Unit, active: Boolean = false) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        isSelected = active
        contentDescription = label
        isFocusable = true
        setOnClickListener { close(action) }
        addView(ImageView(context).apply {
            setImageResource(icon)
            imageTintList = ColorStateList.valueOf(accent)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (active) ColorUtils.blendARGB(accent, Color.BLACK, .75f) else 0xF51B201E.toInt())
                setStroke(dp(2), accent)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        addView(TextView(context).apply {
            text = if (active) "$label ✓" else label
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFAED.toInt())
            setShadowLayer(5f, 0f, 1f, android.graphics.Color.BLACK)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            maxLines = 1
            setBackgroundColor(0x990F1613.toInt())
        })
    }
    init {
        setWillNotDraw(false)
        tag = "lens_modes_menu"
        addView(face)
        nodes.forEach { addView(it) }
        setOnClickListener { close() }
        isFocusableInTouchMode = true
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) close()
        return true
    }

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        val height = MeasureSpec.getSize(h)
        setMeasuredDimension(width, height)
        val side = minOf(diameter, width / 3, height)
        val cell = minOf(dp(92), height / 3)
        val itemWidth = minOf(dp(118), width - side)
        val icon = minOf(dp(62), (cell - dp(24)).coerceAtLeast(cell / 2), itemWidth)
        fun exact(v: Int) = MeasureSpec.makeMeasureSpec(v, MeasureSpec.EXACTLY)
        face.measure(exact(side), exact(side))
        nodes.forEach {
            it.getChildAt(0).layoutParams.apply { this.width = icon; this.height = icon }
            val pad = icon / 4
            it.getChildAt(0).setPadding(pad, pad, pad, pad)
            it.getChildAt(1).layoutParams.apply { this.width = itemWidth; this.height = cell - icon }
            it.measure(exact(itemWidth), exact(cell))
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val side = face.measuredWidth
        val fy = (anchorY - side / 2).coerceIn(0, height - side)
        val fx = if (right) width - side else 0
        face.layout(fx, fy, fx + side, fy + side)
        val cell = nodes.first().measuredHeight
        val top = (anchorY - cell - nodes[1].getChildAt(0).measuredHeight / 2).coerceIn(0, height - 3 * cell)
        nodes.forEachIndexed { i, node ->
            val w = node.measuredWidth
            val x = minOf(width - w, side + if (i == 1) dp(52) else dp(5))
            val left = if (right) width - x - w else x
            val y = top + i * cell
            node.layout(left, y, left + w, y + cell)
        }
        render(progress)
    }

    private fun phase(start: Float, span: Float) = ((progress - start) / span).coerceIn(0f, 1f)
    private fun render(value: Float) {
        progress = value
        face.scaleX = 1f + .09f * kotlin.math.sin(value * Math.PI).toFloat()
        face.scaleY = face.scaleX
        nodes.forEachIndexed { i, node ->
            val p = phase(.21f + .085f * i, .46f)
            node.pivotX = node.width / 2f
            node.pivotY = node.getChildAt(0).height / 2f
            node.translationX = (face.left + face.width / 2f - node.left - node.pivotX) * (1 - p)
            node.translationY = (face.top + face.height / 2f - node.top - node.pivotY) * (1 - p)
            node.alpha = p
            node.scaleX = p
            node.scaleY = p
            node.getChildAt(1).alpha = phase(.67f + i * .055f, .22f)
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val x = face.left + face.width / 2f
        val y = face.top + face.height / 2f
        val ring = phase(.03f, .5f)
        ink.color = accent
        ink.strokeWidth = density * 1.6f
        for (radius in intArrayOf(face.width / 2 + dp(9), face.width / 2 + dp(74))) {
            ink.style = Paint.Style.FILL
            ink.alpha = (28 * ring).toInt()
            canvas.drawCircle(x, y, radius * ring, ink)
            ink.style = Paint.Style.STROKE
            ink.alpha = (105 * ring).toInt()
            canvas.drawCircle(x, y, radius * ring, ink)
        }
        ink.style = Paint.Style.FILL
        for (node in nodes) {
            val dx = node.left + node.pivotX - x
            val dy = node.top + node.pivotY - y
            val line = phase(.14f, .48f)
            ink.color = accent
            ink.alpha = (120 * line).toInt()
            canvas.drawLine(x, y, x + dx * line, y + dy * line, ink)
            ink.alpha = (32 * node.alpha).toInt()
            canvas.drawCircle(x + dx, y + dy, node.pivotY + dp(5), ink)
            ink.color = ColorUtils.blendARGB(accent, Color.WHITE, .7f)
            ink.alpha = (250 * phase(.76f, .24f)).toInt()
            canvas.drawCircle(x + dx * .52f, y + dy * .52f, dp(2).toFloat(), ink)
        }
    }

    fun open() = transition(1f, 440L) {}
    fun close(after: () -> Unit = {}) {
        if (closing) return
        closing = true
        transition(0f, 290L) { dismiss(); after() }
    }
    fun cancel() {
        animator?.removeAllListeners()
        animator?.cancel()
        animator = null
    }
    private fun transition(to: Float, ms: Long, done: () -> Unit) {
        cancel()
        if (!animateMotion || progress == to) { render(to); done(); return }
        animator = ValueAnimator.ofFloat(progress, to).apply {
            duration = ms
            interpolator = PathInterpolator(.4f, 0f, .2f, 1f)
            addUpdateListener { render(it.animatedValue as Float) }
            doOnEnd { done() }
            start()
        }
    }
}
