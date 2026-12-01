package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.graphics.Bitmap
import dev.zuno.brain.Behavior
import dev.zuno.brain.Mood
import dev.zuno.brain.PetMotion
import dev.zuno.brain.ScrollDir
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

class PetView(
    ctx: Context,
    private val sheet: SpriteSheet,
    private val motion: PetMotion,
    private val stills: Map<Mood, Bitmap>,
    private val moodSheets: Map<Mood, SpriteSheet> = emptyMap(),
) : View(ctx) {

    var mood = Mood.Normal
    private val bobPx = 3f * ctx.resources.displayMetrics.density

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val src = Rect()
    private val dst = Rect(0, 0, sheet.frameW, sheet.frameH)
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private var clock = 0f
    private var walkMs = 0f
    private var lookDir: ScrollDir? = null
    private var lookT = 0f
    val lookActive: Boolean get() = lookT > 0f
    var lookStills: Map<ScrollDir, Bitmap> = emptyMap()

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

    /** Pet watches a swipe: Up = something passes upward, Down = downward. Decays by itself. */
    fun look(dir: ScrollDir) {
        lookDir = dir
        lookT = 1f
    }

    fun advance(dt: Float) {
        clock += dt
        if (lookT > 0f) lookT = max(0f, lookT - dt / 0.8f)
        if (motion.behavior == Behavior.Walk) walkMs += dt * 1000f
    }

    override fun onDraw(canvas: Canvas) {
        val cur = moodSheets[mood] ?: sheet
        val frame = if (motion.behavior == Behavior.Walk) cur.frameAt(walkMs.toInt()) else 0
        src.set(frame * sheet.frameW, 0, (frame + 1) * sheet.frameW, sheet.frameH)
        val breath = if (motion.behavior == Behavior.Idle) 1f + 0.015f * (1f + sin(2f * PI.toFloat() * clock / 2.5f)) else 1f
        canvas.save()
        if (!motion.facingRight) canvas.scale(-1f, 1f, width / 2f, 0f)
        canvas.scale(motion.squashX, motion.squashY * breath, width / 2f, height.toFloat())
        val ld = lookDir
        val lookStill = if (lookT > 0f && ld != null && mood == Mood.Normal) lookStills[ld] else null
        if (lookT > 0f && ld != null && lookStill == null) {
            // No look art yet: lean back for up, forward for down, easing out.
            val e = lookT * lookT * (3f - 2f * lookT)
            val sign = if (ld == ScrollDir.Up) -1f else 1f
            canvas.rotate(sign * 6f * e, width / 2f, height.toFloat())
            canvas.scale(1f, 1f + (if (ld == ScrollDir.Up) 0.03f else -0.03f) * e, width / 2f, height.toFloat())
        }
        val still = lookStill ?: stills[mood]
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
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    dragging = true
                    motion.grab()
                }
                if (dragging) {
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
                if (dragging) {
                    val stale = e.eventTime - lastT > 80
                    motion.release(if (stale) 0f else velX, if (stale) 0f else velY)
                } else {
                    motion.tap()
                }
                dragging = false
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) motion.release(0f, 0f)
                dragging = false
            }
        }
        return true
    }
}
