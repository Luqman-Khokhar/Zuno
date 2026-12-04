package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import dev.zuno.brain.Spark
import dev.zuno.brain.SparkShape
import dev.zuno.brain.Tint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Draws trail and landing particles, fading out with age. */
class FxArt(ctx: Context) {
    private val colors = Tint.values().associateWith {
        ctx.getColor(
            when (it) {
                Tint.Yellow -> R.color.aim_dot
                Tint.Cream -> R.color.game_card_text
                Tint.Orange -> R.color.game_gold
                Tint.Pink -> R.color.pad_sticky
                Tint.Green -> R.color.pad_trampoline
                Tint.Blue -> R.color.pad_ice
            },
        )
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ctx.resources.displayMetrics.density
        color = ctx.getColor(R.color.aim_edge)
    }
    private val path = Path()

    fun draw(canvas: Canvas, sparks: List<Spark>) {
        for (s in sparks) {
            if (s.age <= 0f) continue
            val left = (1f - s.age / s.life).coerceIn(0f, 1f)
            fill.color = colors.getValue(s.tint)
            fill.alpha = (255 * left).toInt()
            edge.alpha = (200 * left).toInt()
            shape(s.shape, s.x, s.y, s.radius * (0.5f + 0.5f * left))
            canvas.drawPath(path, fill)
            canvas.drawPath(path, edge)
        }
    }

    private fun shape(kind: SparkShape, x: Float, y: Float, r: Float) {
        path.rewind()
        when (kind) {
            SparkShape.Dot -> path.addCircle(x, y, r, Path.Direction.CW)
            SparkShape.Star -> {
                for (i in 0 until 8) {
                    val a = -PI / 2 + i * PI / 4
                    val d = if (i % 2 == 0) r * 1.3f else r * 0.45f
                    val px = x + (cos(a) * d).toFloat()
                    val py = y + (sin(a) * d).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            SparkShape.Heart -> {
                path.moveTo(x, y + r)
                path.cubicTo(x - 1.8f * r, y - 0.2f * r, x - 0.8f * r, y - 1.4f * r, x, y - 0.45f * r)
                path.cubicTo(x + 0.8f * r, y - 1.4f * r, x + 1.8f * r, y - 0.2f * r, x, y + r)
                path.close()
            }
        }
    }
}
