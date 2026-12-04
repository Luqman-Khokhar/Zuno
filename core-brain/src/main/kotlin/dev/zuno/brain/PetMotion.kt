package dev.zuno.brain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

enum class Behavior { Idle, Walk, Dragged, Falling }

/** Points of a flight yet to happen; those from [bounceAt] on come after the first contact. */
data class Preview(val points: List<Pair<Float, Float>>, val bounceAt: Int)

/**
 * Pure-Kotlin pet movement: walk / idle cycle, drag, throw, gravity, bounce, tap hop.
 * Positions are window top-left in px. [dp] is px per dp, so all tuning below is in dp.
 */
class PetMotion(private val dp: Float, private val rng: Random = Random.Default) {

    var behavior = Behavior.Idle
        private set
    var x = 0f
        private set
    var y = 0f
        private set
    var facingRight = true
        private set

    /** Vertical offset of the tap hop in px (<= 0 = up). Apply on top of [y]. */
    var hopOffset = 0f
        private set
    var squashX = 1f
        private set
    var squashY = 1f
        private set

    /** Told about contacts during a flight. */
    var onBlockHit: (Block) -> Unit = {}
    var onFloorHit: () -> Unit = {}

    /** Share of speed kept after hitting a wall, floor or block. */
    var bounce = BOUNCE

    /** 1 = normal pace. */
    var speedScale = 1f

    /** false keeps the pet idle (e.g. asleep). */
    var canWalk = true
        set(value) {
            field = value
            if (!value && behavior == Behavior.Walk) startIdle()
        }

    val isActive get() = behavior != Behavior.Idle || hopT < HOP_END

    private var w = 0f
    private var h = 0f
    private var screenW = 0f
    private var floorY = 0f
    private var vx = 0f
    private var vy = 0f
    private var timer = 1f
    private var dir = 1
    private var hopT = HOP_END
    private var pending = 0f

    private val maxX get() = max(0f, screenW - w)
    private val maxY get() = max(0f, floorY - h)

    private var blocks: List<Block> = emptyList()
    private var perch: Block? = null
    private var insetX = 0f
    private var insetTop = 0f
    private var insetBottom = 0f

    /** Empty space between the window edges and the body, used when hitting blocks. */
    fun setBodyInsets(side: Float, top: Float, bottom: Float) {
        insetX = side
        insetTop = top
        insetBottom = bottom
    }

    /** Replace the solid blocks. If the one he stands on is gone, he drops. */
    fun setBlocks(next: List<Block>) {
        blocks = next
        val p = perch ?: return
        if (p !in next) {
            perch = null
            if (behavior == Behavior.Idle || behavior == Behavior.Walk) drop(0f)
        }
    }

    fun setSize(w: Int, h: Int) {
        this.w = w.toFloat()
        this.h = h.toFloat()
    }

    fun setBounds(screenW: Int, floorY: Int) {
        this.screenW = screenW.toFloat()
        this.floorY = floorY.toFloat()
        x = x.coerceIn(0f, maxX)
        y = if (perch == null && (behavior == Behavior.Walk || behavior == Behavior.Idle)) maxY else y.coerceIn(0f, maxY)
    }

    fun placeOnFloor(atX: Float) {
        perch = null
        x = atX.coerceIn(0f, maxX)
        y = maxY
        startIdle()
    }

    fun step(dt: Float) {
        when (behavior) {
            Behavior.Walk -> {
                x += dir * WALK_SPEED * dp * speedScale * dt
                if (x <= 0f) { x = 0f; turn(1) } else if (x >= maxX) { x = maxX; turn(-1) }
                timer -= dt
                if (timer <= 0f) startIdle()
                perch?.let {
                    if (!over(it)) {
                        perch = null
                        drop(dir * WALK_SPEED * dp * speedScale)
                    }
                }
            }
            Behavior.Idle -> {
                timer -= dt
                if (timer <= 0f) startWalk()
            }
            Behavior.Falling -> {
                // Flight moves in fixed slices, so it is the same at any frame rate and matches the aim line.
                pending += dt
                while (pending >= FLIGHT_STEP - SLACK && behavior == Behavior.Falling) {
                    pending -= FLIGHT_STEP
                    fall(FLIGHT_STEP)
                }
            }
            Behavior.Dragged -> {}
        }
        stepHop(dt)
    }

    fun tap() {
        if (behavior == Behavior.Idle || behavior == Behavior.Walk) hopT = 0f
    }

    fun grab() {
        perch = null
        behavior = Behavior.Dragged
        vx = 0f
        vy = 0f
        hopT = HOP_END
        hopOffset = 0f
        squashX = 1f
        squashY = 1f
    }

    fun dragTo(px: Float, py: Float) {
        if (behavior != Behavior.Dragged) return
        x = px.coerceIn(0f, maxX)
        y = py.coerceIn(0f, maxY)
    }

    /** Release a drag with finger velocity in px/s. */
    fun release(velX: Float, velY: Float) {
        if (behavior != Behavior.Dragged) return
        val cap = MAX_THROW * dp
        vx = velX.coerceIn(-cap, cap)
        vy = velY.coerceIn(-cap, cap)
        if (abs(vx) > 20f * dp) facingRight = vx > 0f
        pending = 0f
        behavior = Behavior.Falling
    }

    /**
     * Where a release at ([velX], [velY]) from here would take him, icons and powers included: a copy of
     * him is flown ahead, so the aim line cannot disagree with the real throw. One point per [every] steps.
     */
    fun preview(velX: Float, velY: Float, dots: Int, every: Int = 3): Preview {
        val dt = FLIGHT_STEP
        val ghost = PetMotion(dp, Random(0))
        ghost.w = w
        ghost.h = h
        ghost.screenW = screenW
        ghost.floorY = floorY
        ghost.insetX = insetX
        ghost.insetTop = insetTop
        ghost.insetBottom = insetBottom
        ghost.blocks = blocks
        ghost.bounce = bounce
        ghost.facingRight = facingRight
        ghost.x = x
        ghost.y = y
        ghost.grab()
        ghost.release(velX, velY)
        val out = ArrayList<Pair<Float, Float>>()
        var bounceAt = -1
        while (out.size < dots && ghost.behavior == Behavior.Falling) {
            var i = 0
            while (i++ < every && ghost.behavior == Behavior.Falling) {
                val wasX = ghost.vx
                val wasY = ghost.vy
                ghost.step(dt)
                // In clear air only gravity changes his speed, so anything else was a contact.
                val hit = ghost.vx != wasX || abs(ghost.vy - (wasY + GRAVITY * dp * dt)) > 0.01f
                if (hit && bounceAt < 0) bounceAt = out.size
            }
            out.add(ghost.x to ghost.y)
        }
        return Preview(out, if (bounceAt < 0) out.size else bounceAt)
    }

    private fun fall(dt: Float) {
        perch = null
        vy += GRAVITY * dp * dt
        val fromX = x
        val fromY = y
        x += vx * dt
        y += vy * dt
        if (x < 0f) { x = 0f; vx = abs(vx) * bounce } else if (x > maxX) { x = maxX; vx = -abs(vx) * bounce }
        if (y < 0f) { y = 0f; vy = abs(vy) * bounce }
        for (b in blocks) hit(b, fromX, fromY, dt)
        if (y >= maxY) {
            y = maxY
            onFloorHit()
            land(dt)
        }
    }

    private fun land(dt: Float, restitution: Float = bounce, friction: Float = FLOOR_FRICTION) {
        if (vy > MIN_BOUNCE_SPEED * dp) {
            vy = -vy * restitution
            hopT = LAND_START
        } else {
            vy = 0f
        }
        vx *= max(0f, 1f - friction * dt)
        if (vy == 0f && abs(vx) < 12f * dp) {
            vx = 0f
            startIdle()
        }
    }

    /** Only a side crossed during this step is solid, so a pet dropped inside a block falls out of it. */
    private fun hit(b: Block, fromX: Float, fromY: Float, dt: Float) {
        val feet = y + h - insetBottom
        val fromFeet = fromY + h - insetBottom
        val head = y + insetTop
        val fromHead = fromY + insetTop
        if (vy >= 0f && fromFeet <= b.top + EDGE && feet >= b.top && over(b)) {
            y = b.top - h + insetBottom
            // Only a landing from above: leaving or sliding along the icon he stands on is no new hit.
            if (fromFeet < b.top - EDGE) onBlockHit(b)
            when (b.pad) {
                Pad.Lava -> launch()
                Pad.Sticky -> {
                    vx = 0f
                    vy = 0f
                    perch = b
                    startIdle()
                }
                else -> {
                    land(dt, restitution(b), if (b.pad == Pad.Ice) ICE_FRICTION else FLOOR_FRICTION)
                    if (vy == 0f) perch = b
                }
            }
        } else if (vy < 0f && fromHead >= b.bottom - EDGE && head < b.bottom && over(b)) {
            y = b.bottom - insetTop
            vy = -vy * restitution(b)
            onBlockHit(b)
        } else if (feet > b.top + EDGE && head < b.bottom - EDGE) {
            val side = w - insetX
            if (vx > 0f && fromX + side <= b.left + EDGE && x + side > b.left) {
                x = b.left - side
                vx = -vx * restitution(b)
                onBlockHit(b)
            } else if (vx < 0f && fromX + insetX >= b.right - EDGE && x + insetX < b.right) {
                x = b.right - insetX
                vx = -vx * restitution(b)
                onBlockHit(b)
            }
        }
    }

    private fun restitution(b: Block) = when (b.pad) {
        Pad.Trampoline -> TRAMPOLINE_BOUNCE
        Pad.Sticky -> 0f
        else -> bounce
    }

    /** Lava throws him back up, and sideways too so he cannot hop on one spot for ever. */
    private fun launch() {
        vy = -LAVA_SPEED * dp
        if (abs(vx) < LAVA_DRIFT * dp) {
            // Keep going the way he moves: after a wall bounce, facing would send him straight back in.
            val right = if (vx != 0f) vx > 0f else facingRight
            vx = (if (right) LAVA_DRIFT else -LAVA_DRIFT) * dp
        }
        hopT = LAND_START
    }

    /** His middle is above [b]. */
    private fun over(b: Block) = x + w / 2f in b.left..b.right

    private fun drop(velX: Float) {
        pending = 0f
        behavior = Behavior.Falling
        vx = velX
        vy = 0f
    }

    private fun startIdle() {
        behavior = Behavior.Idle
        timer = 1f + rng.nextFloat() * 2f
    }

    private fun startWalk() {
        if (!canWalk) { startIdle(); return }
        behavior = Behavior.Walk
        timer = 3f + rng.nextFloat() * 5f
        if (rng.nextFloat() < 0.3f) dir = -dir
        facingRight = dir > 0
    }

    private fun turn(d: Int) {
        dir = d
        facingRight = d > 0
    }

    private fun stepHop(dt: Float) {
        if (hopT >= HOP_END) return
        hopT += dt
        if (hopT >= HOP_END) {
            hopOffset = 0f
            squashX = 1f
            squashY = 1f
            return
        }
        val t = hopT
        when {
            t < HOP_WINDUP -> {
                val u = t / HOP_WINDUP
                hopOffset = 0f
                squashY = 1f - 0.15f * u
                squashX = 1f + 0.12f * u
            }
            t < LAND_START -> {
                val u = (t - HOP_WINDUP) / (LAND_START - HOP_WINDUP)
                hopOffset = if (behavior == Behavior.Falling) 0f else -HOP_HEIGHT * dp * 4f * u * (1f - u)
                squashY = 1f + 0.05f * sin(PI.toFloat() * u)
                squashX = 1f - 0.03f * sin(PI.toFloat() * u)
            }
            else -> {
                val u = (t - LAND_START) / (HOP_END - LAND_START)
                hopOffset = 0f
                squashY = 0.88f + 0.12f * u
                squashX = 1.08f - 0.08f * u
            }
        }
    }

    companion object {
        const val WALK_SPEED = 60f
        const val GRAVITY = 2400f
        const val BOUNCE = 0.35f
        const val MIN_BOUNCE_SPEED = 240f
        const val FLOOR_FRICTION = 6f
        const val MAX_THROW = 3000f
        const val HOP_HEIGHT = 28f
        private const val EDGE = 0.5f
        private const val FLIGHT_STEP = 1f / 60f
        /** Frame times wobble; a slice this nearly due is taken now. */
        private const val SLACK = 0.002f
        private const val TRAMPOLINE_BOUNCE = 0.85f
        private const val ICE_FRICTION = 0.2f
        private const val LAVA_SPEED = 1400f
        private const val LAVA_DRIFT = 220f
        private const val HOP_WINDUP = 0.10f
        private const val LAND_START = 0.40f
        private const val HOP_END = 0.50f
    }
}
