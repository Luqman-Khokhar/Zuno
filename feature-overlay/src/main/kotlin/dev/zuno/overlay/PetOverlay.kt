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
import dev.zuno.brain.Block
import dev.zuno.brain.Mood
import dev.zuno.brain.PetMotion
import dev.zuno.brain.ScrollAct
import dev.zuno.brain.ScrollDir
import dev.zuno.brain.ScrollPerformer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Owns the overlay window and the frame loop. Window is pet-sized only, so touches elsewhere pass through. */
class PetOverlay(private val ctx: Context, small: Boolean = false) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val density = ctx.resources.displayMetrics.density
    private val cellDp = if (small) SMALL_CELL_PX_DP else CELL_PX_DP
    private val sheet = SpriteSheet.load(ctx, cellDp * density)
    private val motion = PetMotion(density)
    private val stills = mapOf(
        Mood.LowBattery to SpriteSheet.loadStill(ctx, "zuno/moods/low_battery.png", cellDp * density),
    )
    private val moodSheets = mapOf(
        Mood.Sleepy to SpriteSheet.load(ctx, cellDp * density, "walk_sleepy"),
        Mood.Exhausted to SpriteSheet.load(ctx, cellDp * density, "walk_exhausted"),
        Mood.Zombie to SpriteSheet.load(ctx, cellDp * density, "walk_zombie"),
    )
    private val performer = ScrollPerformer()
    private val actSheets = HashMap<ScrollAct, SpriteSheet>()
    private val view = PetView(ctx, sheet, motion, stills, moodSheets).also { v ->
        v.onGrab = {
            performer.reset()
            syncAct()
        }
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
    private var screenW = 0

    private val frameCb = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastNanos == 0L) lastNanos = frameTimeNanos
            val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
            val interval = when {
                motion.behavior == Behavior.Dragged -> 0f
                motion.isActive || performer.act != ScrollAct.None -> 1f / 30f
                else -> 1f / 10f
            }
            if (dt >= interval - 0.004f) {
                lastNanos = frameTimeNanos
                // The swipe window and act timings follow real time, also at the 10 fps idle rate.
                performer.step(min(dt, 0.25f))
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
        performer.reset()
        syncAct()
        actSheets.clear()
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

    fun onSwipe(dir: ScrollDir, newSwipe: Boolean) {
        if (motion.behavior == Behavior.Dragged || motion.behavior == Behavior.Falling) return
        // He sits and watches in every mood; the mood art returns when he gets up.
        performer.onScroll(dir, newSwipe)
        syncAct()
    }

    fun setBlocks(blocks: List<Block>) = motion.setBlocks(blocks)

    fun setMood(mood: Mood) {
        view.mood = mood
        motion.canWalk = performer.act == ScrollAct.None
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
        syncAct()
        view.advance(dt)
        applyPosition()
        view.invalidate()
    }

    /** Swaps the view to the current scroll animation. The window grows to the full cell while one plays. */
    private fun syncAct() {
        val act = performer.act
        val next = if (act == ScrollAct.None) null else actSheets.getOrPut(act) {
            SpriteSheet.load(ctx, cellDp * density, actAsset(act), fullCell = true)
        }
        motion.canWalk = next == null
        view.actMs = next?.let { min((performer.elapsed * 1000f).toInt(), if (act.onceMs != null) it.totalMs - 1 else Int.MAX_VALUE) } ?: 0
        if (view.actSheet === next) return
        view.actSheet = next
        lp.width = next?.frameW ?: sheet.frameW
        lp.height = next?.frameH ?: sheet.frameH
        lastX = Int.MIN_VALUE
        applyPosition()
        view.invalidate()
    }

    private fun actAsset(act: ScrollAct) = when (act) {
        ScrollAct.Up -> "scroll_up"
        ScrollAct.Down -> "scroll_down"
        ScrollAct.Peek -> "scroll_peek"
        ScrollAct.Spin -> "scroll_spin"
        ScrollAct.Fall -> "scroll_fall"
        ScrollAct.KnockedOut -> "scroll_ko"
        ScrollAct.GetUp -> "scroll_getup"
        ScrollAct.Watch, ScrollAct.None -> "scroll_watch"
    }

    private fun applyPosition() {
        var nx = motion.x.roundToInt()
        var ny = (motion.y + motion.hopOffset).roundToInt()
        view.actSheet?.let {
            // Same cell, wider crop: keep the feet where they are and the whole animation on screen.
            val k = cellDp * density
            nx = (nx - (SpriteSheet.WALK_CROP_X * k).roundToInt()).coerceIn(0, max(0, screenW - it.frameW))
            ny -= (SpriteSheet.WALK_CROP_Y * k).roundToInt()
        }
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
        val k = cellDp * density
        motion.setBodyInsets(BODY_SIDE * k, BODY_TOP * k, BODY_BOTTOM * k)
        motion.setBounds(w, h - nav)
        screenW = w
    }

    companion object {
        /** dp per sheet pixel: 0.5 -> 256px cell shows as 128dp, pet ~93dp tall. */
        private const val CELL_PX_DP = 0.5f
        /** Zuno Block: about the height of a home screen icon. */
        private const val SMALL_CELL_PX_DP = 0.32f
        /** Empty cell px around the walking body inside the cropped window. */
        private const val BODY_SIDE = 27f
        private const val BODY_TOP = 12f
        private const val BODY_BOTTOM = 4f
    }
}
