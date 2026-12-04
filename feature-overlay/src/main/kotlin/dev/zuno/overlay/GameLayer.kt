package dev.zuno.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.view.WindowManager
import dev.zuno.brain.Block
import dev.zuno.brain.Effects
import dev.zuno.brain.Pop
import dev.zuno.brain.StarGame
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Full-screen drawing of a game round: stars, points and the score bar. Never takes touches. */
class GameLayer(ctx: Context) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private var game: StarGame? = null
    private val art = PadArt(ctx)
    private var blocks: List<Block> = emptyList()
    private val pops = ArrayList<Pair<Pop, Float>>()
    private var added = false
    private var effects: Effects? = null
    private val fxArt = FxArt(ctx)
    private var screenW = 0
    private var screenH = 0

    private val view = object : View(ctx) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ctx.getColor(R.color.aim_edge)
            style = Paint.Style.STROKE
            strokeWidth = 2f * dp
            strokeJoin = Paint.Join.ROUND
        }
        private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        private val star = Path()
        private val bar = RectF()

        override fun onDraw(canvas: Canvas) {
            effects?.let { fxArt.draw(canvas, it.sparks) }
            val g = game ?: return
            blocks.forEach { art.draw(canvas, it) }
            for (s in g.stars) {
                val r = (if (s.gold) 17f else 13f) * dp
                shape(s.x, s.y, r)
                fill.color = context.getColor(if (s.gold) R.color.game_gold else R.color.aim_dot)
                canvas.drawPath(star, fill)
                canvas.drawPath(star, edge)
                // Gold is also marked with a ring, not by colour alone.
                if (s.gold) {
                    // Pale inside dark, so the ring reads on light and dark backgrounds alike.
                    canvas.drawCircle(s.x, s.y, r + 5f * dp, edge)
                    fill.style = Paint.Style.STROKE
                    fill.strokeWidth = 2f * dp
                    fill.color = context.getColor(R.color.game_card_text)
                    canvas.drawCircle(s.x, s.y, r + 7f * dp, fill)
                    fill.style = Paint.Style.FILL
                }
            }
            for ((p, age) in pops) {
                outlined(canvas, context.getString(R.string.game_pop, p.points), p.x, p.y - age * 40f * dp, 20f)
            }
            val line = context.getString(R.string.game_hud, g.score, g.target, ceil(g.timeLeft).toInt(), g.combo)
            text.textSize = 18f * dp
            val half = text.measureText(line) / 2f + 18f * dp
            bar.set(width / 2f - half, 46f * dp, width / 2f + half, 86f * dp)
            fill.color = context.getColor(R.color.aim_edge)
            canvas.drawRoundRect(bar, 20f * dp, 20f * dp, fill)
            text.style = Paint.Style.FILL
            text.color = context.getColor(R.color.aim_dot)
            canvas.drawText(line, width / 2f, 72f * dp, text)
        }

        private fun outlined(canvas: Canvas, s: String, x: Float, y: Float, size: Float) {
            text.textSize = size * dp
            text.style = Paint.Style.STROKE
            text.strokeWidth = 4f * dp
            text.color = context.getColor(R.color.aim_edge)
            canvas.drawText(s, x, y, text)
            text.style = Paint.Style.FILL
            text.color = context.getColor(R.color.aim_dot)
            canvas.drawText(s, x, y, text)
        }

        private fun shape(x: Float, y: Float, r: Float) {
            star.rewind()
            for (i in 0 until 10) {
                val a = -PI / 2 + i * PI / 5
                val d = if (i % 2 == 0) r else r * 0.5f
                val px = x + (cos(a) * d).toFloat()
                val py = y + (sin(a) * d).toFloat()
                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
        }
    }

    /** Icons on screen, so their powers show during a round. */
    fun setBlocks(next: List<Block>) {
        blocks = next
        view.invalidate()
    }

    fun show(round: StarGame, screenW: Int, screenH: Int) {
        game = round
        pops.clear()
        resize(screenW, screenH)
        sync()
    }

    /**
     * Trails and bursts share this window: two see-through layers of ours on top of each other would be
     * opaque enough for Android to block touches to the apps below.
     */
    fun showEffects(next: Effects, screenW: Int, screenH: Int) {
        effects = next
        resize(screenW, screenH)
        sync()
    }

    private fun resize(w: Int, h: Int) {
        screenW = w
        screenH = h
    }

    /** The window exists only while there is something to draw. */
    private fun sync() {
        val needed = game != null || effects?.alive == true
        if (needed && !added) {
            wm.addView(view, passThroughParams(view.context, screenW, screenH))
            added = true
        } else if (!needed && added) {
            runCatching { wm.removeView(view) }
            added = false
        }
        if (added) view.invalidate()
    }

    fun update(dt: Float, earned: List<Pop>) {
        pops.replaceAll { it.first to it.second + dt }
        pops.removeAll { it.second > POP_S }
        earned.forEach { pops.add(it to 0f) }
        view.invalidate()
    }

    /** Ends the round drawing; sparks still in the air finish first. */
    fun hide() {
        game = null
        sync()
    }

    /** Screen off, rotation or the pet going away: drop everything now. */
    fun remove() {
        effects?.clear()
        hide()
    }

    private companion object {
        const val POP_S = 0.8f
    }
}
