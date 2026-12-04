package dev.zuno.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
import dev.zuno.brain.ArenaLevels
import dev.zuno.brain.Block

/**
 * Game mode's own screen: covers the home screen completely and shows copies of app icons where the level
 * puts them. Takes touches, so it always has an Exit button and closes itself if left alone.
 */
class ArenaLayer(private val ctx: Context, private val onExit: () -> Unit, private val onGo: () -> Unit) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private var blocks: List<Block> = emptyList()
    private var picks: List<Bitmap> = emptyList()
    private var pool: List<Bitmap> = emptyList()
    private var banner = ""
    private var added = false

    val isOpen get() = added

    private val canvasView = object : View(ctx) {
        private val back = Paint()
        private val tile = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ctx.getColor(R.color.arena_tile) }
        private val picture = Paint(Paint.FILTER_BITMAP_FLAG)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            textSize = 15f * dp
            color = ctx.getColor(R.color.game_card_text)
        }
        private val box = RectF()

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            back.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), ctx.getColor(R.color.arena_top), ctx.getColor(R.color.arena_bottom), Shader.TileMode.CLAMP)
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), back)
            blocks.forEachIndexed { i, b ->
                box.set(b.left, b.top, b.right, b.bottom)
                // A plain tile until the pictures arrive, and behind any see-through icon.
                val icon = picks.getOrNull(i)
                if (icon == null) canvas.drawRoundRect(box, 16f * dp, 16f * dp, tile) else canvas.drawBitmap(icon, null, box, picture)
            }
            canvas.drawText(banner, width / 2f, 130f * dp, text)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            poke()
            return true
        }
    }

    private val exit = button(R.string.arena_exit) { onExit() }

    private val cardTitle = TextView(ctx).apply {
        gravity = Gravity.CENTER
        textSize = 22f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(ctx.getColor(R.color.aim_dot))
    }

    private val cardText = TextView(ctx).apply {
        gravity = Gravity.CENTER
        textSize = 15f
        setTextColor(ctx.getColor(R.color.game_card_text))
        setPadding(0, px(8), 0, px(12))
        setLineSpacing(0f, 1.25f)
    }

    private val cardGo = button(R.string.arena_start) { poke(); onGo() }

    /** Shown between levels. Nothing starts until its button is pressed. */
    private val card = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(18), px(18), px(18), px(12))
        background = GradientDrawable().apply {
            setColor(ctx.getColor(R.color.aim_edge))
            cornerRadius = 24f * dp
        }
        addView(cardTitle)
        addView(cardText)
        addView(cardGo, LinearLayout.LayoutParams.MATCH_PARENT, px(52))
        addView(button(R.string.arena_exit) { onExit() }, LinearLayout.LayoutParams.MATCH_PARENT, px(52))
        visibility = View.GONE
    }

    private val root = FrameLayout(ctx).apply {
        addView(canvasView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        addView(
            exit,
            FrameLayout.LayoutParams(px(84), px(48), Gravity.TOP or Gravity.END).apply { setMargins(0, px(36), px(8), 0) },
        )
        addView(
            card,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply { setMargins(px(32), 0, px(32), 0) },
        )
    }

    private val timeout = Runnable { onExit() }

    fun show(screenW: Int, screenH: Int) {
        if (added) return
        blocks = emptyList()
        picks = emptyList()
        banner = ""
        card.visibility = View.GONE
        wm.addView(root, params(screenW, screenH))
        added = true
        listenForHome(true)
        poke()
        AppIcons.load(ctx, (ArenaLevels.ICON * dp).toInt()) {
            if (!added) return@load
            pool = it
            deal()
        }
    }

    fun setLevel(next: List<Block>, title: String) {
        blocks = next
        banner = title
        card.visibility = View.GONE
        deal()
    }

    fun showCard(title: String, text: String, go: Int) {
        blocks = emptyList()
        banner = ""
        cardTitle.text = title
        cardText.text = text
        cardGo.setText(go)
        card.visibility = View.VISIBLE
        poke()
        canvasView.invalidate()
    }

    /** Someone is playing: start the idle countdown again. */
    fun poke() {
        root.removeCallbacks(timeout)
        if (added) root.postDelayed(timeout, IDLE_MS)
    }

    fun hide() {
        root.removeCallbacks(timeout)
        pool = emptyList()
        picks = emptyList()
        if (!added) return
        listenForHome(false)
        runCatching { wm.removeView(root) }
        added = false
    }

    /** Home or recents over the launcher changes nothing the scanner can see, so take the system's word for it. */
    private val home = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = onExit()
    }

    private fun listenForHome(on: Boolean) {
        val app = ctx.applicationContext
        if (!on) {
            runCatching { app.unregisterReceiver(home) }
            return
        }
        @Suppress("DEPRECATION") val filter = IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(home, filter, Context.RECEIVER_EXPORTED) else app.registerReceiver(home, filter)
    }

    private fun deal() {
        picks = if (pool.isEmpty()) emptyList() else pool.shuffled().let { s -> List(blocks.size) { s[it % s.size] } }
        canvasView.invalidate()
    }

    private fun button(label: Int, onClick: () -> Unit) = Button(ctx).apply {
        setText(label)
        setTextColor(ctx.getColor(R.color.aim_edge))
        backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.aim_dot))
        setOnClickListener { onClick() }
    }

    private fun px(v: Int) = (v * dp).toInt()

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.OPAQUE,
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
