package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import dev.zuno.brain.Block
import dev.zuno.brain.Pad

/** Draws a power on its icon: a coloured frame and its name, so colour is never the only sign. */
class PadArt(private val ctx: Context) {
    private val dp = ctx.resources.displayMetrics.density
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * dp
    }
    private val tag = Paint(Paint.ANTI_ALIAS_FLAG)
    private val name = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        textSize = 11f * dp
        color = ctx.getColor(R.color.aim_edge)
    }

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
        val label = ctx.getString(
            when (pad) {
                Pad.Trampoline -> R.string.pad_trampoline
                Pad.Ice -> R.string.pad_ice
                Pad.Sticky -> R.string.pad_sticky
                Pad.Lava -> R.string.pad_lava
            },
        )
        frame.color = color
        canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, 16f * dp, 16f * dp, frame)
        val x = (b.left + b.right) / 2f
        val half = name.measureText(label) / 2f + 6f * dp
        tag.color = color
        canvas.drawRoundRect(x - half, b.top - 9f * dp, x + half, b.top + 8f * dp, 8f * dp, 8f * dp, tag)
        canvas.drawText(label, x, b.top + 3.5f * dp, name)
    }
}
