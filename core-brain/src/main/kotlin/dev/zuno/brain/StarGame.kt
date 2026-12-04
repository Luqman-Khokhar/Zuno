package dev.zuno.brain

import kotlin.math.hypot
import kotlin.random.Random

data class Star(val x: Float, val y: Float, val gold: Boolean)

/** Points just earned at a star, for the on-screen "+30". */
data class Pop(val x: Float, val y: Float, val points: Int)

enum class RoundState { Running, Won, TimeUp, Left }

/**
 * One Star Hunt round: stars sit above the home screen icons, only a flying pet can take them, and each
 * star or newly bounced-off icon in a flight raises the multiplier. Positions are screen px.
 */
class StarGame(
    private val dp: Float,
    private val screenW: Float,
    private val floorY: Float,
    blocks: List<Block>,
    petX: Float,
    petY: Float,
    private val rng: Random = Random.Default,
    /** Score that wins the round before time runs out; 0 = no goal. */
    val target: Int = 0,
) {
    var state = RoundState.Running
        private set
    var score = 0
        private set
    var combo = 1
        private set
    var timeLeft = ROUND_S
        private set
    var stars: List<Star> = emptyList()
        private set

    private var blocks = blocks
    private var awayFor = 0f
    private var gone = false
    private var airGrabUsed = false
    private val bounced = HashSet<Block>()

    init {
        fill(petX, petY)
    }

    /** An empty list means the home screen is gone; a different one means another page, so new stars. */
    fun setBlocks(next: List<Block>, petX: Float, petY: Float) {
        gone = next.isEmpty()
        if (gone) return
        awayFor = 0f
        if (next == blocks) return
        blocks = next
        stars = emptyList()
        fill(petX, petY)
    }

    /** One extra mid-air pull per flight. */
    fun tryGrab(flying: Boolean): Boolean {
        if (!flying) return true
        if (airGrabUsed) return false
        airGrabUsed = true
        return true
    }

    fun hitBlock(b: Block) {
        if (b.pad == Pad.Lava) hitFloor() else if (bounced.add(b)) raiseCombo()
    }

    fun hitFloor() {
        combo = 1
        bounced.clear()
    }

    /** The pet's middle went from ([fromX], [fromY]) to ([x], [y]) during [dt]. */
    fun step(dt: Float, fromX: Float, fromY: Float, x: Float, y: Float, behavior: Behavior): List<Pop> {
        if (state != RoundState.Running) return emptyList()
        timeLeft -= dt
        if (gone) {
            awayFor += dt
            if (awayFor >= AWAY_S) state = RoundState.Left
            return emptyList()
        }
        val pops = ArrayList<Pop>()
        if (behavior == Behavior.Falling) {
            val taken = stars.filter { distance(it, fromX, fromY, x, y) <= REACH * dp }
            if (taken.isNotEmpty()) {
                stars = stars - taken.toSet()
                for (s in taken) {
                    val points = (if (s.gold) GOLD else PLAIN) * combo
                    score += points
                    pops.add(Pop(s.x, s.y, points))
                    raiseCombo()
                }
            }
        } else if (behavior != Behavior.Dragged) {
            hitFloor()
            airGrabUsed = false
        }
        if (target > 0 && score >= target) {
            state = RoundState.Won
            stars = emptyList()
        } else if (timeLeft <= 0f) {
            timeLeft = 0f
            state = RoundState.TimeUp
            stars = emptyList()
        } else {
            fill(x, y)
        }
        return pops
    }

    private fun raiseCombo() {
        combo = minOf(combo + 1, MAX_COMBO)
    }

    /** Closest the pet's path came to the star, so a fast throw cannot jump over it. */
    private fun distance(s: Star, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax
        val dy = by - ay
        val len = dx * dx + dy * dy
        val t = if (len == 0f) 0f else (((s.x - ax) * dx + (s.y - ay) * dy) / len).coerceIn(0f, 1f)
        return hypot(s.x - ax - t * dx, s.y - ay - t * dy)
    }

    private fun fill(petX: Float, petY: Float) {
        if (blocks.isEmpty()) return
        while (stars.size < STARS) {
            val spot = pick(petX, petY) ?: return
            val gold = spot.second < floorY * GOLD_ZONE && rng.nextFloat() < GOLD_CHANCE
            stars = stars + Star(spot.first, spot.second, gold)
        }
    }

    /** Mostly just above an icon, sometimes any open spot; never in or hugging an icon, on the pet or on another star. */
    private fun pick(petX: Float, petY: Float): Pair<Float, Float>? {
        val above = blocks.map { (it.left + it.right) / 2f to it.top - ABOVE * dp }.filter { free(it, petX, petY) }
        if (above.isNotEmpty() && rng.nextFloat() < ABOVE_CHANCE) return above[rng.nextInt(above.size)]
        repeat(TRIES) {
            val x = MARGIN * dp + rng.nextFloat() * (screenW - 2 * MARGIN * dp)
            val y = TOP * dp + rng.nextFloat() * (floorY - (TOP + BOTTOM) * dp)
            if (free(x to y, petX, petY)) return x to y
        }
        return above.firstOrNull()
    }

    private fun free(p: Pair<Float, Float>, petX: Float, petY: Float): Boolean {
        val (x, y) = p
        return x in MARGIN * dp..screenW - MARGIN * dp && y in TOP * dp..floorY - BOTTOM * dp &&
            hypot(x - petX, y - petY) > FROM_PET * dp && blocks.none { inside(it, x, y, CLEAR * dp) } && stars.none { hypot(x - it.x, y - it.y) < APART * dp }
    }

    /** Blocks are solid, so a star in one could never be taken. */
    private fun inside(b: Block, x: Float, y: Float, pad: Float) =
        x > b.left - pad && x < b.right + pad && y > b.top - pad && y < b.bottom + pad

    companion object {
        const val ROUND_S = 30f
        const val STARS = 3
        const val PLAIN = 10
        const val GOLD = 50
        const val MAX_COMBO = 5
        /** Pet and star radius together, dp. */
        const val REACH = 36f
        /** Keeps stars clear of the status bar and score, dp. */
        const val TOP = 110f
        const val BOTTOM = 80f
        const val MARGIN = 24f
        private const val ABOVE = 26f
        private const val CLEAR = 14f
        private const val ABOVE_CHANCE = 0.7f
        private const val FROM_PET = 90f
        private const val APART = 70f
        private const val GOLD_ZONE = 0.4f
        private const val GOLD_CHANCE = 0.5f
        private const val AWAY_S = 1.2f
        private const val TRIES = 40
    }
}
