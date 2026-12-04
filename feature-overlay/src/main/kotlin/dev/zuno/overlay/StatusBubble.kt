package dev.zuno.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import dev.zuno.brain.Mood
import dev.zuno.brain.PetStats

/** What the long-press bubble says. [todayMin] is null without usage access. */
data class PetStatus(val name: String, val mood: Mood, val stats: PetStats, val todayMin: Int?)

/** Small card by the pet. Closes on a touch elsewhere or after a few seconds. */
class StatusBubble(private val ctx: Context, private val onHide: () -> Unit, private val onClosed: () -> Unit) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private var card: View? = null
    private val timeout = Runnable { hide() }

    val isOpen get() = card != null

    /** Sits above [petTop], or below [petBottom] when he is high up. */
    fun show(status: PetStatus, petTop: Int, petBottom: Int, screenW: Int, screenH: Int) {
        hide()
        val view = build(status)
        val above = petTop > screenH / 2
        val lp = windowParams(minOf(screenW - px(40), px(340)), WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.CENTER_HORIZONTAL or if (above) Gravity.BOTTOM else Gravity.TOP
            y = if (above) screenH - petTop + px(8) else petBottom + px(8)
        }
        wm.addView(view, lp)
        card = view
        view.postDelayed(timeout, OPEN_MS)
    }

    fun hide() {
        val view = card ?: return
        view.removeCallbacks(timeout)
        card = null
        runCatching { wm.removeView(view) }
        onClosed()
    }

    private fun build(s: PetStatus): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(16), px(14), px(16), px(14))
        background = GradientDrawable().apply {
            setColor(ctx.getColor(R.color.bubble_bg))
            cornerRadius = 20f * dp
            setStroke(px(2), ctx.getColor(R.color.aim_edge))
        }
        addView(text(ctx.getString(R.string.status_title, s.name, ctx.getString(moodWordRes(s.mood))), 18f))
        s.todayMin?.let { addView(text(ctx.getString(R.string.status_today, it / 60, it % 60), 13f)) }
        addView(stat(R.string.status_mood, s.stats.mood, R.color.stat_mood))
        addView(stat(R.string.status_energy, s.stats.energy, R.color.stat_energy))
        addView(stat(R.string.status_health, s.stats.health, R.color.stat_health))
        addView(
            Button(ctx).apply {
                setText(R.string.status_hide)
                setTextColor(ctx.getColor(R.color.bubble_primary))
                backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.bubble_track))
                setOnClickListener { hide(); onHide() }
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(48)).apply { topMargin = px(10) },
        )
        setOnTouchListener { v, e ->
            if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) hide()
            if (e.actionMasked == MotionEvent.ACTION_UP) v.performClick()
            true
        }
    }

    private fun stat(label: Int, value: Int, color: Int) = LinearLayout(ctx).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, px(8), 0, 0)
        addView(text(ctx.getString(R.string.status_stat, ctx.getString(label), value), 13f), LinearLayout.LayoutParams(px(96), LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(
            ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = value
                progressTintList = ColorStateList.valueOf(ctx.getColor(color))
                progressBackgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.bubble_track))
            },
            LinearLayout.LayoutParams(0, px(10), 1f),
        )
    }

    private fun text(value: String, size: Float) = TextView(ctx).apply {
        text = value
        textSize = size
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(ctx.getColor(R.color.aim_edge))
    }

    private fun px(v: Int) = (v * dp).toInt()

    private companion object {
        const val OPEN_MS = 8_000L
    }
}

/** The yellow tab at the screen edge while he is away; a tap brings him back. */
class EdgeTab(private val ctx: Context, private val onBack: () -> Unit) {
    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private var tab: View? = null

    fun show() {
        if (tab != null) return
        val view = TextView(ctx).apply {
            setText(R.string.status_back)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(ctx.getColor(R.color.aim_edge))
            setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
            val r = 24f * dp
            background = GradientDrawable().apply {
                setColor(ctx.getColor(R.color.aim_dot))
                cornerRadii = floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
            }
            setOnClickListener { onBack() }
        }
        val lp = windowParams(WindowManager.LayoutParams.WRAP_CONTENT, (48 * dp).toInt()).apply {
            gravity = Gravity.END or Gravity.BOTTOM
            y = (180 * dp).toInt()
        }
        wm.addView(view, lp)
        tab = view
    }

    fun hide() {
        val view = tab ?: return
        tab = null
        runCatching { wm.removeView(view) }
    }
}

private fun windowParams(w: Int, h: Int) = WindowManager.LayoutParams(
    w, h,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT,
).apply {
    if (Build.VERSION.SDK_INT >= 28) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
