package dev.zuno.brain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class SparkShape { Dot, Star, Heart }

enum class Tint { Yellow, Cream, Orange, Pink, Green, Blue }

/** One particle, screen px. It stays hidden until [age] passes zero, so a trail starts behind the pet. */
class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val shape: SparkShape,
    val tint: Tint,
    val radius: Float,
    val life: Float,
    val gravity: Float,
    var age: Float = 0f,
)

/** Flight trails and landing bursts. Watches how the pet moves; changes nothing about him. */
class Effects(private val dp: Float, private val rng: Random = Random.Default) {

    private val list = ArrayList<Spark>()
    val sparks: List<Spark> get() = list
    val alive get() = list.isNotEmpty()

    private var lastX = 0f
    private var lastY = 0f
    private var flying = false
    private var fallSpeed = 0f
    private var travelled = 0f
    private var count = 0

    fun clear() {
        list.clear()
        flying = false
        fallSpeed = 0f
    }

    /** Middle of the pet at ([x], [y]) with his feet at [feetY], after [dt] seconds. */
    fun step(dt: Float, x: Float, y: Float, feetY: Float, behavior: Behavior, trail: Fx?, burst: Fx?) {
        age(dt)
        val now = behavior == Behavior.Falling
        if (behavior == Behavior.Dragged) fallSpeed = 0f
        else if (flying && dt > 0f) {
            val vy = (y - lastY) / dt
            if (trail != null) emitTrail(trail, x, y, hypot(x - lastX, y - lastY), dt)
            if (vy > 0f) fallSpeed = maxOf(fallSpeed, vy)
            // Stopped or rebounded after a real fall: that was a landing.
            if ((vy <= 0f || !now) && fallSpeed > HARD * dp) {
                if (burst != null) emitBurst(burst, x, feetY)
                fallSpeed = 0f
            } else if (vy <= 0f) fallSpeed = 0f
        }
        if (!now) fallSpeed = 0f
        flying = now
        lastX = x
        lastY = y
    }

    private fun age(dt: Float) {
        for (s in list) {
            s.age += dt
            if (s.age <= 0f) continue
            s.vy += s.gravity * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
        }
        list.removeAll { it.age >= it.life }
    }

    private fun emitTrail(trail: Fx, x: Float, y: Float, moved: Float, dt: Float) {
        if (moved / dt < SLOW * dp) return
        travelled += moved
        val gap = GAP * dp
        while (travelled >= gap) {
            travelled -= gap
            val back = if (moved == 0f) 0f else (travelled / moved).coerceIn(0f, 1f)
            val px = x - (x - lastX) * back
            val py = y - (y - lastY) * back
            count++
            add(
                when (trail) {
                    Fx.Comet -> Spark(px, py, 0f, 0f, SparkShape.Dot, if (count % 2 == 0) Tint.Orange else Tint.Yellow, 9f * dp, 0.45f, 0f, HIDE)
                    Fx.Rainbow -> Spark(px, py, 0f, 0f, SparkShape.Dot, Tint.values()[count % Tint.values().size], 7f * dp, 0.7f, 0f, HIDE)
                    else -> Spark(px + spread(14f), py + spread(14f), spread(30f), spread(30f), SparkShape.Star, if (count % 3 == 0) Tint.Cream else Tint.Yellow, 6f * dp, 0.6f, 0f, HIDE)
                },
            )
        }
    }

    private fun emitBurst(burst: Fx, x: Float, y: Float) {
        val n = when (burst) {
            Fx.Fireworks -> 22
            Fx.Hearts -> 7
            else -> 10
        }
        repeat(n) { i ->
            add(
                when (burst) {
                    Fx.Hearts -> Spark(x + spread(24f), y - 10f * dp, spread(60f), -(70f + rng.nextFloat() * 90f) * dp, SparkShape.Heart, Tint.Pink, 8f * dp, 0.9f, 0f)
                    Fx.Fireworks -> {
                        val a = 2.0 * PI * i / n
                        val v = (140f + rng.nextFloat() * 160f) * dp
                        Spark(x, y - 14f * dp, (cos(a) * v).toFloat(), (sin(a) * v).toFloat(), SparkShape.Star, Tint.values()[i % Tint.values().size], 6f * dp, 0.8f, 380f * dp)
                    }
                    else -> {
                        val side = if (i % 2 == 0) 1f else -1f
                        Spark(x + side * rng.nextFloat() * 18f * dp, y, side * (30f + rng.nextFloat() * 90f) * dp, -rng.nextFloat() * 50f * dp, SparkShape.Dot, Tint.Cream, (4f + rng.nextFloat() * 4f) * dp, 0.5f, 0f)
                    }
                },
            )
        }
    }

    private fun spread(range: Float) = (rng.nextFloat() - 0.5f) * range * dp

    private fun add(s: Spark) {
        if (list.size >= MAX) list.removeAt(0)
        list.add(s)
    }

    companion object {
        const val MAX = 120
        /** A fall faster than this, dp/s, makes a burst when it ends. */
        private const val HARD = 350f
        private const val SLOW = 150f
        private const val GAP = 18f
        private const val HIDE = -0.05f
    }
}
