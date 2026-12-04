package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import dev.zuno.brain.Block
import dev.zuno.brain.Pad
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Draws a power on its icon: a coloured glow and a badge with its own symbol, so colour is never the only sign. */
class PadArt(private val ctx: Context) {
    private val dp = ctx.resources.displayMetrics.density
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ctx.getColor(R.color.aim_edge)
        strokeWidth = 2f * dp
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    fun draw(canvas: Canvas, b: Block) {
        val pad = b.pad ?: return
        val color = ctx.getColor(
            when (pad) {
                Pad.Trampoline -> R.color.pad_trampoline
                Pad.Ice -> R.color.pad_ice
                Pad.Sticky -> R.color.pad_sticky
                Pad.Lava -> R.color.pad_lava
            },
        )
        glow.color = color
        for ((spread, width, alpha) in RINGS) {
            glow.strokeWidth = width * dp
            glow.alpha = alpha
            val s = spread * dp
            canvas.drawRoundRect(b.left - s, b.top - s, b.right + s, b.bottom + s, 16f * dp + s, 16f * dp + s, glow)
        }
        val x = b.right - 4f * dp
        val y = b.top + 4f * dp
        disc.color = ink.color
        canvas.drawCircle(x, y, 13f * dp, disc)
        disc.color = color
        canvas.drawCircle(x, y, 11.5f * dp, disc)
        symbol(canvas, pad, x, y)
    }

    private fun symbol(canvas: Canvas, pad: Pad, x: Float, y: Float) {
        path.rewind()
        when (pad) {
            // A coiled spring.
            Pad.Trampoline -> {
                ink.style = Paint.Style.STROKE
                path.moveTo(x - 5f * dp, y + 6f * dp)
                path.lineTo(x + 5f * dp, y + 6f * dp)
                path.lineTo(x - 5f * dp, y + 2f * dp)
                path.lineTo(x + 5f * dp, y - 2f * dp)
                path.lineTo(x - 5f * dp, y - 6f * dp)
                path.lineTo(x + 5f * dp, y - 6f * dp)
            }
            // A snowflake.
            Pad.Ice -> {
                ink.style = Paint.Style.STROKE
                for (i in 0 until 3) {
                    val a = PI / 2 + i * PI / 3
                    val dx = (cos(a) * 7.0).toFloat() * dp
                    val dy = (sin(a) * 7.0).toFloat() * dp
                    path.moveTo(x - dx, y - dy)
                    path.lineTo(x + dx, y + dy)
                }
            }
            // A drop of goo.
            Pad.Sticky -> {
                ink.style = Paint.Style.FILL
                path.moveTo(x, y - 7f * dp)
                path.cubicTo(x + 2f * dp, y - 3f * dp, x + 6f * dp, y, x + 5f * dp, y + 3f * dp)
                path.cubicTo(x + 3f * dp, y + 8f * dp, x - 3f * dp, y + 8f * dp, x - 5f * dp, y + 3f * dp)
                path.cubicTo(x - 6f * dp, y, x - 2f * dp, y - 3f * dp, x, y - 7f * dp)
                path.close()
            }
            // A flame with a forked tip.
            Pad.Lava -> {
                ink.style = Paint.Style.FILL
                path.moveTo(x + dp, y - 8f * dp)
                path.cubicTo(x + 2f * dp, y - 4f * dp, x + 7f * dp, y - 2f * dp, x + 5f * dp, y + 3f * dp)
                path.cubicTo(x + 3f * dp, y + 8f * dp, x - 4f * dp, y + 8f * dp, x - 5.5f * dp, y + 3f * dp)
                path.cubicTo(x - 6.5f * dp, y, x - 4f * dp, y - 3f * dp, x - 3f * dp, y - 5f * dp)
                path.lineTo(x - dp, y - dp)
                path.close()
            }
        }
        canvas.drawPath(path, ink)
    }

    private companion object {
        /** Spread outside the icon, stroke width (dp) and alpha, faint to strong. */
        val RINGS = listOf(Triple(7f, 4f, 50), Triple(4f, 4f, 110), Triple(1f, 3f, 255))
    }
}
