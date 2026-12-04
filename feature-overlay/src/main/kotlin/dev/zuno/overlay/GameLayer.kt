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
import dev.zuno.brain.RoundResult
import dev.zuno.brain.StarBank
import dev.zuno.brain.StarGame
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Full-screen drawing of a Star Hunt round: stars, points and the score bar. Never takes touches. */
class GameLayer(ctx: Context) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val dp = ctx.resources.displayMetrics.density
    private var game: StarGame? = null
    private var result: RoundResult? = null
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
            result?.let { card(canvas, it); return }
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
            val line = context.getString(R.string.game_hud, g.score, ceil(g.timeLeft).toInt(), g.combo)
            text.textSize = 18f * dp
            val half = text.measureText(line) / 2f + 18f * dp
            bar.set(width / 2f - half, 46f * dp, width / 2f + half, 86f * dp)
            fill.color = context.getColor(R.color.aim_edge)
            canvas.drawRoundRect(bar, 20f * dp, 20f * dp, fill)
            text.style = Paint.Style.FILL
            text.color = context.getColor(R.color.aim_dot)
            canvas.drawText(line, width / 2f, 72f * dp, text)
        }

        /** The end of a round: score, best, and what went into the bank. */
        private fun card(canvas: Canvas, r: RoundResult) {
            val res = context.resources
            val left = res.getQuantityString(R.plurals.game_paid_left, r.paidLeft, r.paidLeft)
            val (pay, note) = when {
                r.earned > 0 -> context.getString(if (r.doubled) R.string.game_earned_double else R.string.game_earned, r.earned) to left
                r.score == 0 -> context.getString(R.string.game_none) to left
                else -> context.getString(R.string.game_practice) to context.getString(R.string.game_practice_note, StarBank.PAID_ROUNDS)
            }
            val cream = context.getColor(R.color.game_card_text)
            val yellow = context.getColor(R.color.aim_dot)
            // Text, size in dp, colour, distance below the card top.
            val lines = listOf(
                Line(context.getString(R.string.game_over), 20f, cream, 40f),
                Line(context.getString(R.string.game_score, r.score), 44f, yellow, 96f),
                Line(if (r.newBest) context.getString(R.string.game_new_best) else context.getString(R.string.game_best, r.best), 17f, if (r.newBest) yellow else cream, 130f),
                Line(pay, 17f, yellow, 172f),
                Line(note, 14f, cream, 196f),
                Line(context.getString(R.string.game_bank, r.stars), 15f, cream, 232f),
                Line(context.getString(R.string.game_again), 13f, cream, 260f),
            )
            val top = height * 0.28f
            val half = minOf(150f * dp, width / 2f - 16f * dp)
            bar.set(width / 2f - half, top, width / 2f + half, top + 280f * dp)
            fill.color = context.getColor(R.color.aim_edge)
            canvas.drawRoundRect(bar, 28f * dp, 28f * dp, fill)
            text.style = Paint.Style.FILL
            for (l in lines) {
                text.textSize = l.size * dp
                text.color = l.color
                canvas.drawText(l.text, width / 2f, top + l.y * dp, text)
            }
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

    fun showResult(r: RoundResult) {
        result = r
        pops.clear()
        view.invalidate()
    }

    fun show(round: StarGame, screenW: Int, screenH: Int) {
        result = null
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
        val needed = game != null || result != null || effects?.alive == true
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

    /** Ends the round and result drawing; sparks still in the air finish first. */
    fun hide() {
        result = null
        game = null
        sync()
    }

    /** Screen off, rotation or the pet going away: drop everything now. */
    fun remove() {
        effects?.clear()
        hide()
    }

    private class Line(val text: String, val size: Float, val color: Int, val y: Float)

    private companion object {
        const val POP_S = 0.8f
    }
}
