package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.WindowManager

/** Full-screen drawing of the slingshot band and flight preview. Never takes touches; exists only while aiming. */
class AimLayer(ctx: Context) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density

    private var fromX = 0f
    private var fromY = 0f
    private var toX = 0f
    private var toY = 0f
    private var dots: List<Pair<Float, Float>> = emptyList()
    private var bounceAt = 0
    private var power = 0f
    private var added = false

    private val view = object : View(ctx) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ctx.getColor(R.color.aim_dot) }
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ctx.getColor(R.color.aim_edge)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f * dp
        }
        private val band = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ctx.getColor(R.color.aim_edge)
            strokeWidth = 4f * dp
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            // Strength shows as thickness and colour, and a ring at full pull.
            band.strokeWidth = (3f + 5f * power) * dp
            band.color = context.getColor(R.color.aim_edge)
            canvas.drawLine(fromX, fromY, toX, toY, band)
            band.strokeWidth *= 0.55f
            band.color = context.getColor(
                when {
                    power >= FULL -> R.color.pad_lava
                    power >= 0.55f -> R.color.game_gold
                    else -> R.color.pad_trampoline
                },
            )
            canvas.drawLine(fromX, fromY, toX, toY, band)
            canvas.drawCircle(toX, toY, 7f * dp, fill)
            canvas.drawCircle(toX, toY, 7f * dp, edge)
            if (power >= FULL) canvas.drawCircle(toX, toY, 12f * dp, edge)
            dots.forEachIndexed { i, (x, y) ->
                // Past the first bounce the dots are a hint only: smaller and faint.
                val after = i >= maxOf(bounceAt, MIN_SOLID)
                val r = (5f - 3f * i / dots.size) * dp * if (after) 0.75f else 1f
                fill.alpha = if (after) AFTER_ALPHA else 255
                edge.alpha = if (after) AFTER_ALPHA else 255
                canvas.drawCircle(x, y, r, fill)
                canvas.drawCircle(x, y, r, edge)
            }
            fill.alpha = 255
            edge.alpha = 255
        }
    }

    /** Band from the pet to the finger, dots where he would fly. */
    fun show(petX: Float, petY: Float, fingerX: Float, fingerY: Float, path: List<Pair<Float, Float>>, firstBounce: Int, strength: Float, screenW: Int, screenH: Int) {
        fromX = petX
        fromY = petY
        toX = fingerX
        toY = fingerY
        dots = path
        bounceAt = firstBounce
        power = strength
        if (!added) {
            wm.addView(view, passThroughParams(view.context, screenW, screenH))
            added = true
        }
        view.invalidate()
    }

    companion object {
        /** Strength from which the pull counts as full. */
        const val FULL = 0.99f
        private const val AFTER_ALPHA = 140
        /** Even with a contact right at the start, the first dots stay clear so the direction reads. */
        private const val MIN_SOLID = 3
    }

    fun hide() {
        if (!added) return
        runCatching { wm.removeView(view) }
        added = false
    }
}
