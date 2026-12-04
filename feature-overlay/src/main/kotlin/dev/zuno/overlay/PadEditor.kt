package dev.zuno.overlay

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import dev.zuno.brain.Block
import dev.zuno.signals.BlockBus

/**
 * Full-screen layer for giving icons powers. Unlike the other layers it takes touches, so it closes on
 * Done, when the home screen goes away, or after a while with no taps.
 */
class PadEditor(private val ctx: Context, private val onTap: (Block) -> Unit) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private val art = PadArt(ctx)
    private var blocks: List<Block> = emptyList()
    private var added = false

    val isOpen get() = added

    private val canvasView = object : View(ctx) {
        private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * dp
            color = ctx.getColor(R.color.game_card_text)
            pathEffect = DashPathEffect(floatArrayOf(6f * dp, 4f * dp), 0f)
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(ctx.getColor(R.color.pad_dim))
            for (b in blocks) {
                if (b.pad == null) canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, 16f * dp, 16f * dp, outline) else art.draw(canvas, b)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            restartTimer()
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                blocks.lastOrNull { e.rawX in it.left..it.right && e.rawY in it.top..it.bottom }?.let {
                    performClick()
                    onTap(it)
                }
            }
            return true
        }
    }

    private val root = FrameLayout(ctx).apply {
        addView(canvasView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        val bar = LinearLayout(ctx).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(14), 0, px(4), 0)
            background = round(R.color.aim_edge)
            addView(
                TextView(ctx).apply {
                    setText(R.string.pad_hint)
                    setTextColor(ctx.getColor(R.color.game_card_text))
                    textSize = 13f
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            addView(
                Button(ctx).apply {
                    setText(R.string.pad_done)
                    setTextColor(ctx.getColor(R.color.aim_edge))
                    backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.aim_dot))
                    setOnClickListener { hide() }
                },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(46)),
            )
        }
        addView(
            bar,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, px(48), Gravity.TOP).apply {
                setMargins(px(12), px(32), px(12), 0)
            },
        )
    }

    private val timeout = Runnable { hide() }

    fun show(next: List<Block>, screenW: Int, screenH: Int) {
        blocks = next
        if (!added) {
            wm.addView(root, params(screenW, screenH))
            added = true
            BlockBus.editing = true
            restartTimer()
        }
        canvasView.invalidate()
    }

    fun update(next: List<Block>) {
        blocks = next
        canvasView.invalidate()
    }

    fun hide() {
        root.removeCallbacks(timeout)
        if (!added) return
        runCatching { wm.removeView(root) }
        added = false
        BlockBus.editing = false
    }

    private fun restartTimer() {
        root.removeCallbacks(timeout)
        root.postDelayed(timeout, IDLE_MS)
    }

    private fun px(v: Int) = (v * dp).toInt()

    private fun round(color: Int) = GradientDrawable().apply {
        setColor(ctx.getColor(color))
        cornerRadius = 24f * dp
    }

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private companion object {
        const val IDLE_MS = 60_000L
    }
}
