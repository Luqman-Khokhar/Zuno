package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewConfiguration
import android.graphics.Bitmap
import dev.zuno.brain.Behavior
import dev.zuno.brain.Mood
import dev.zuno.brain.PetMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

class PetView(
    ctx: Context,
    private val sheet: SpriteSheet,
    private val motion: PetMotion,
    private val stills: Map<Mood, Bitmap>,
    private val moodSheets: Map<Mood, SpriteSheet> = emptyMap(),
) : View(ctx) {

    var mood = Mood.Normal
    /** Scroll animation to draw instead of the mood art, with the time spent in it. */
    var actSheet: SpriteSheet? = null
    var actMs = 0
    var onGrab: () -> Unit = {}
    /** After any touch, once it has been applied. */
    var onTouched: () -> Unit = {}
    /** True when the long press did something; false leaves the touch an ordinary one. */
    var onLongPress: () -> Boolean = { false }
    /** The finger moved off after a long press: it is a drag after all. */
    var onHoldDragged: () -> Unit = {}
    /** A flick-style drag ended: finger x and sideways speed. */
    var onReleased: (Float, Float) -> Unit = { _, _ -> }
    private var held = false
    private val longPress = Runnable {
        held = onLongPress()
        if (held) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    var onDoubleTap: () -> Unit = {}
    /** Asked as a drag starts; false leaves him alone for this touch. */
    var mayGrab: () -> Boolean = { true }
    private var refused = false
    /** The throw style this drag started with; a round may end under the finger. */
    private var pull: Sling? = null
    private var lastTap = 0L
    /** Set for slingshot throwing: he stays put while the finger pulls. Arguments: down x, y, finger x, y. */
    var sling: Sling? = null

    interface Sling {
        fun aim(downX: Float, downY: Float, x: Float, y: Float)
        fun shoot(downX: Float, downY: Float, x: Float, y: Float)
        fun cancel()
    }
    private val bobPx = 3f * ctx.resources.displayMetrics.density

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val src = Rect()
    private val dst = Rect(0, 0, sheet.frameW, sheet.frameH)
    private val actDst = Rect()
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private var clock = 0f
    private var walkMs = 0f

    private var downX = 0f
    private var downY = 0f
    private var offX = 0f
    private var offY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var lastT = 0L
    private var velX = 0f
    private var velY = 0f
    private var dragging = false

    fun advance(dt: Float) {
        clock += dt
        if (motion.behavior == Behavior.Walk) walkMs += dt * 1000f
    }

    private fun drawAct(canvas: Canvas, a: SpriteSheet) {
        val f = a.frameAt(actMs)
        src.set(f * a.frameW, 0, (f + 1) * a.frameW, a.frameH)
        actDst.set(0, 0, a.frameW, a.frameH)
        canvas.drawBitmap(a.bitmap, src, actDst, paint)
    }

    override fun onDraw(canvas: Canvas) {
        actSheet?.let { drawAct(canvas, it); return }
        val cur = moodSheets[mood] ?: sheet
        val frame = if (motion.behavior == Behavior.Walk) cur.frameAt(walkMs.toInt()) else 0
        src.set(frame * sheet.frameW, 0, (frame + 1) * sheet.frameW, sheet.frameH)
        val breath = if (motion.behavior == Behavior.Idle) 1f + 0.015f * (1f + sin(2f * PI.toFloat() * clock / 2.5f)) else 1f
        canvas.save()
        if (!motion.facingRight) canvas.scale(-1f, 1f, width / 2f, 0f)
        canvas.scale(motion.squashX, motion.squashY * breath, width / 2f, height.toFloat())
        val still = stills[mood]
        if (still != null) {
            val bob = if (motion.behavior == Behavior.Walk) -abs(sin(walkMs / 1000f * 4f * PI.toFloat())) * bobPx else 0f
            canvas.drawBitmap(still, 0f, bob, paint)
        } else {
            canvas.drawBitmap(cur.bitmap, src, dst, paint)
        }
        canvas.restore()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX; downY = e.rawY
                offX = motion.x - e.rawX; offY = motion.y - e.rawY
                lastX = e.rawX; lastY = e.rawY; lastT = e.eventTime
                velX = 0f; velY = 0f
                dragging = false
                refused = false
                held = false
                postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                if (held) {
                    if (hypot(e.rawX - downX, e.rawY - downY) <= slop) return true
                    held = false
                    onHoldDragged()
                }
                if (hypot(e.rawX - downX, e.rawY - downY) > slop) removeCallbacks(longPress)
                if (!dragging && !refused && hypot(e.rawX - downX, e.rawY - downY) > slop) refused = !mayGrab()
                if (!dragging && !refused && hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    dragging = true
                    pull = sling
                    onGrab()
                    motion.grab()
                }
                val s = pull
                if (dragging && s != null) {
                    s.aim(downX, downY, e.rawX, e.rawY)
                } else if (dragging) {
                    val dt = (e.eventTime - lastT) / 1000f
                    if (dt > 0f) {
                        velX = 0.6f * velX + 0.4f * (e.rawX - lastX) / dt
                        velY = 0.6f * velY + 0.4f * (e.rawY - lastY) / dt
                    }
                    lastX = e.rawX; lastY = e.rawY; lastT = e.eventTime
                    motion.dragTo(e.rawX + offX, e.rawY + offY)
                }
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPress)
                if (held) return true
                val s = pull
                if (dragging && s != null) {
                    s.shoot(downX, downY, e.rawX, e.rawY)
                } else if (dragging) {
                    val stale = e.eventTime - lastT > 80
                    motion.release(if (stale) 0f else velX, if (stale) 0f else velY)
                    onReleased(e.rawX, if (stale) 0f else velX)
                } else if (!refused) {
                    if (e.eventTime - lastTap < ViewConfiguration.getDoubleTapTimeout()) {
                        lastTap = 0L
                        onDoubleTap()
                    } else {
                        lastTap = e.eventTime
                        motion.tap()
                    }
                }
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPress)
                pull?.cancel()
                if (dragging) motion.release(0f, 0f)
                dragging = false
            }
        }
        // A finger resting before a drag starts changes nothing; anything else may change his pace.
        if (e.actionMasked != MotionEvent.ACTION_MOVE || dragging) onTouched()
        return true
    }
}
