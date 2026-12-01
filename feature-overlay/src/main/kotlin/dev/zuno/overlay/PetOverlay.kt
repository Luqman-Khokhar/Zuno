package dev.zuno.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.DisplayMetrics
import android.view.Choreographer
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import dev.zuno.brain.Behavior
import dev.zuno.brain.Mood
import dev.zuno.brain.PetMotion
import dev.zuno.brain.ScrollDir
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Owns the overlay window and the frame loop. Window is pet-sized only, so touches elsewhere pass through. */
class PetOverlay(private val ctx: Context) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val density = ctx.resources.displayMetrics.density
    private val sheet = SpriteSheet.load(ctx, CELL_PX_DP * density)
    private val motion = PetMotion(density)
    private val stills = mapOf(
        Mood.LowBattery to SpriteSheet.loadStill(ctx, "zuno/moods/low_battery.png", CELL_PX_DP * density),
    )
    private val moodSheets = mapOf(
        Mood.Sleepy to SpriteSheet.load(ctx, CELL_PX_DP * density, "walk_sleepy"),
        Mood.Exhausted to SpriteSheet.load(ctx, CELL_PX_DP * density, "walk_exhausted"),
        Mood.Zombie to SpriteSheet.load(ctx, CELL_PX_DP * density, "walk_zombie"),
    )
    private val view = PetView(ctx, sheet, motion, stills, moodSheets).also { v ->
        v.lookStills = listOf(ScrollDir.Up to "zuno/moods/look_up.png", ScrollDir.Down to "zuno/moods/look_down.png")
            .mapNotNull { (d, p) -> runCatching { SpriteSheet.loadStill(ctx, p, CELL_PX_DP * density) }.getOrNull()?.let { d to it } }.toMap()
    }
    private val choreographer = Choreographer.getInstance()

    private val lp = WindowManager.LayoutParams(
        sheet.frameW,
        sheet.frameH,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private var added = false
    private var running = false
    private var lastNanos = 0L
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE

    private val frameCb = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastNanos == 0L) lastNanos = frameTimeNanos
            val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
            val interval = when {
                motion.behavior == Behavior.Dragged -> 0f
                motion.isActive || view.lookActive -> 1f / 30f
                else -> 1f / 10f
            }
            if (dt >= interval - 0.004f) {
                lastNanos = frameTimeNanos
                tick(min(dt, 0.05f))
            }
            choreographer.postFrameCallback(this)
        }
    }

    fun show() {
        if (added) return
        refreshBounds()
        motion.placeOnFloor(ctx.resources.displayMetrics.widthPixels / 2f)
        applyPosition()
        wm.addView(view, lp)
        added = true
    }

    fun resume() {
        if (!added || running) return
        running = true
        lastNanos = 0L
        choreographer.postFrameCallback(frameCb)
    }

    fun pause() {
        running = false
        choreographer.removeFrameCallback(frameCb)
    }

    fun hide() {
        pause()
        if (added) {
            runCatching { wm.removeView(view) }
            added = false
        }
    }

    fun onSwipe(dir: ScrollDir) {
        view.look(dir)
    }

    fun setMood(mood: Mood) {
        view.mood = mood
        motion.canWalk = true
        motion.speedScale = when (mood) {
            Mood.LowBattery -> 0.5f
            Mood.Zombie -> 0.4f
            Mood.Sleepy -> 0.5f
            Mood.Exhausted -> 0.7f
            Mood.Sad -> 0.8f
            else -> 1f
        }
        view.invalidate()
    }

    fun onConfigChanged() {
        refreshBounds()
        applyPosition()
    }

    private fun tick(dt: Float) {
        motion.step(dt)
        view.advance(dt)
        applyPosition()
        view.invalidate()
    }

    private fun applyPosition() {
        val nx = motion.x.roundToInt()
        val ny = (motion.y + motion.hopOffset).roundToInt()
        if (nx == lastX && ny == lastY) return
        lastX = nx
        lastY = ny
        lp.x = nx
        lp.y = ny
        if (added) wm.updateViewLayout(view, lp)
    }

    private fun refreshBounds() {
        val w: Int
        val h: Int
        val nav: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val m = wm.currentWindowMetrics
            w = m.bounds.width()
            h = m.bounds.height()
            nav = m.windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
        } else {
            val real = DisplayMetrics()
            val app = DisplayMetrics()
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(real)
            @Suppress("DEPRECATION") wm.defaultDisplay.getMetrics(app)
            w = real.widthPixels
            h = real.heightPixels
            nav = max(0, real.heightPixels - app.heightPixels)
        }
        motion.setSize(sheet.frameW, sheet.frameH)
        motion.setBounds(w, h - nav)
    }

    companion object {
        /** dp per sheet pixel: 0.5 -> 256px cell shows as 128dp, pet ~93dp tall. */
        private const val CELL_PX_DP = 0.5f
    }
}
