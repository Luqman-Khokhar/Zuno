package dev.zuno.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Choreographer
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.WindowInsets
import android.view.WindowManager
import dev.zuno.brain.ArenaLevels
import dev.zuno.brain.Behavior
import dev.zuno.brain.Block
import dev.zuno.brain.Effects
import dev.zuno.brain.FxSlot
import dev.zuno.brain.HideRules
import dev.zuno.brain.Mood
import dev.zuno.brain.PetMotion
import dev.zuno.brain.Pads
import dev.zuno.brain.RoundResult
import dev.zuno.brain.StarBank
import dev.zuno.brain.RoundState
import dev.zuno.brain.StarGame
import dev.zuno.signals.BlockBus
import dev.zuno.signals.UsageDays
import dev.zuno.signals.UsagePermission
import dev.zuno.brain.ScrollAct
import dev.zuno.brain.ScrollDir
import dev.zuno.brain.ScrollPerformer
import dev.zuno.brain.Slingshot
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.concurrent.thread

/** Owns the overlay window and the frame loop. Window is pet-sized only, so touches elsewhere pass through. */
class PetOverlay(private val ctx: Context, private val small: Boolean = false, private val slingshot: Boolean = false) {

    private val wm = ctx.getSystemService(WindowManager::class.java)
    private val density = ctx.resources.displayMetrics.density
    private val cellDp = if (small) SMALL_CELL_PX_DP else CELL_PX_DP
    private val sheet = SpriteSheet.load(ctx, cellDp * density)
    private val motion = PetMotion(density).apply { if (small) bounce = BLOCK_BOUNCE }
    private val aimLayer = AimLayer(ctx)
    private val gameLayer = GameLayer(ctx)
    private val effects = Effects(density)
    private var game: StarGame? = null
    private val arena = ArenaLayer(ctx, ::endGame, ::startLevel)
    private var level = 1
    @Volatile private var underGoalYesterday = false
    private var blocks: List<Block> = emptyList()
    private var found: List<Block> = emptyList()
    private var spots = ZunoPrefs.pads(ctx)
    private val padEditor = PadEditor(ctx, ::cyclePad)
    private var editBy = 0L
    private val sling = object : PetView.Sling {
        override fun aim(downX: Float, downY: Float, x: Float, y: Float) {
            val v = Slingshot.velocity(downX, downY, x, y, screenW.toFloat(), screenH.toFloat(), density)
            // The preview follows the middle of the pet window.
            val halfW = sheet.frameW / 2f
            val halfH = sheet.frameH / 2f
            // A shorter line during a round, so the stars still take judging.
            val dots = when {
                game != null -> ROUND_DOTS
                small -> BLOCK_DOTS
                else -> FREE_DOTS
            }
            val ahead = if (v.x == 0f && v.y == 0f) null else motion.preview(v.x, v.y, dots)
            val path = ahead?.points.orEmpty().map { it.first + halfW to it.second + halfH }
            val power = Slingshot.power(v, density)
            buzzAtFull(power)
            arena.poke()
            aimLayer.show(motion.x + halfW, motion.y + halfH, x, y, path, ahead?.bounceAt ?: 0, power, screenW, screenH)
        }

        override fun shoot(downX: Float, downY: Float, x: Float, y: Float) {
            val v = Slingshot.velocity(downX, downY, x, y, screenW.toFloat(), screenH.toFloat(), density)
            aimLayer.hide()
            atFull = false
            motion.release(v.x, v.y)
        }

        override fun cancel() {
            atFull = false
            aimLayer.hide()
        }
    }
    private var atFull = false
    private val stills = mapOf(
        Mood.LowBattery to SpriteSheet.loadStill(ctx, "zuno/moods/low_battery.png", cellDp * density),
    )
    private val moodSheets = mapOf(
        Mood.Sleepy to SpriteSheet.load(ctx, cellDp * density, "walk_sleepy"),
        Mood.Exhausted to SpriteSheet.load(ctx, cellDp * density, "walk_exhausted"),
        Mood.Zombie to SpriteSheet.load(ctx, cellDp * density, "walk_zombie"),
    )
    private val performer = ScrollPerformer()
    /** Set by the service: what the bubble shows, and what "hide him" does. */
    var status: () -> PetStatus? = { null }
    var onHideAsked: () -> Unit = {}
    private val bubble = StatusBubble(ctx, onHide = { onHideAsked() }, onClosed = { motion.canWalk = !arena.isOpen && performer.act == ScrollAct.None })
    private val actSheets = HashMap<ScrollAct, SpriteSheet>()
    private val view = PetView(ctx, sheet, motion, stills, moodSheets).also { v ->
        if (slingshot) v.sling = sling
        v.mayGrab = { game?.tryGrab(motion.behavior == Behavior.Falling) ?: true }
        v.onDoubleTap = { if (arena.isOpen) endGame() else startGame() }
        v.onGrab = {
            performer.reset()
            syncAct()
        }
        v.onTouched = ::wake
        v.onLongPress = ::showStatus
        v.onHoldDragged = { bubble.hide() }
        v.onReleased = { fingerX, velX ->
            if (!arena.isOpen && HideRules.droppedOffEdge(fingerX, screenW.toFloat(), velX, density)) v.post { onHideAsked() }
        }
    }
    private val choreographer = Choreographer.getInstance()

    private val lp = WindowManager.LayoutParams(
        sheet.frameW,
        sheet.frameH,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private var added = false
    private var running = false
    private var lastNanos = 0L
    private var lastX = Int.MIN_VALUE
    private var lastY = Int.MIN_VALUE
    private var screenW = 0
    private var screenH = 0
    private var floorY = 0

    private val frameCb = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastNanos == 0L) lastNanos = frameTimeNanos
            val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
            val interval = frameInterval()
            if (dt >= interval - 0.004f) {
                lastNanos = frameTimeNanos
                // The swipe window and act timings follow real time, also at the 10 fps idle rate.
                performer.step(min(dt, 0.25f))
                // The cap only absorbs stalls: it must stay above the interval, or idle time runs slow.
                tick(min(dt, max(0.05f, interval + 0.025f)))
            }
            // Sleep until shortly before the next frame is due instead of waking on every screen refresh.
            val wait = frameInterval() - (frameTimeNanos - lastNanos) / 1_000_000_000f - FRAME_LEAD
            choreographer.removeFrameCallback(this)
            choreographer.postFrameCallbackDelayed(this, max(0f, wait * 1000f).toLong())
        }
    }

    private fun frameInterval() = when {
        motion.behavior == Behavior.Dragged -> 0f
        game != null -> 1f / 60f
        motion.isActive || effects.alive || performer.act != ScrollAct.None -> 1f / 30f
        else -> 1f / 10f
    }

    /** Something just happened: do not sit out the rest of a slow idle wait. */
    private fun wake() {
        if (!running) return
        choreographer.removeFrameCallback(frameCb)
        choreographer.postFrameCallback(frameCb)
    }

    /** One tick as the pull reaches full strength. */
    private fun buzzAtFull(power: Float) {
        val full = power >= AimLayer.FULL
        if (full && !atFull) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        atFull = full
    }

    fun show() {
        if (added) return
        refreshBounds()
        motion.placeOnFloor(ctx.resources.displayMetrics.widthPixels / 2f)
        applyPosition()
        wm.addView(view, lp)
        added = true
    }

    fun resume() {
        if (!added || running) return
        running = true
        lastNanos = 0L
        choreographer.postFrameCallback(frameCb)
    }

    /** Takes him off the screen, or puts him back on the floor where he left. */
    fun setHidden(hidden: Boolean) {
        if (hidden && added) {
            pause()
            runCatching { wm.removeView(view) }
            added = false
        } else if (!hidden && !added) {
            refreshBounds()
            motion.placeOnFloor(motion.x)
            lastX = Int.MIN_VALUE
            applyPosition()
            wm.addView(view, lp)
            added = true
        }
    }

    private fun showStatus(): Boolean {
        if (!added || arena.isOpen || padEditor.isOpen) return false
        val now = status() ?: return false
        motion.canWalk = false
        bubble.show(now, lp.y, lp.y + lp.height, screenW, screenH)
        return true
    }

    fun pause() {
        bubble.hide()
        padEditor.hide()
        endGame()
        gameLayer.remove()
        aimLayer.hide()
        performer.reset()
        syncAct()
        actSheets.clear()
        running = false
        choreographer.removeFrameCallback(frameCb)
    }

    fun hide() {
        pause()
        if (added) {
            runCatching { wm.removeView(view) }
            added = false
        }
    }

    fun onSwipe(dir: ScrollDir, newSwipe: Boolean) {
        if (arena.isOpen || motion.behavior == Behavior.Dragged || motion.behavior == Behavior.Falling) return
        // He sits and watches in every mood; the mood art returns when he gets up.
        performer.onScroll(dir, newSwipe)
        syncAct()
        wake()
    }

    fun setBlocks(raw: List<Block>) {
        found = raw
        val next = Pads.apply(spots, raw, PAD_TOLERANCE * density)
        blocks = next
        if (arena.isOpen) {
            // Game mode has its own blocks; the real screen only matters if it goes away.
            if (next.isEmpty()) endGame()
            return
        }
        motion.setBlocks(next)
        wake()
        gameLayer.setBlocks(next)
        // The result card must not follow the user into another app.
        if (next.isEmpty() && game == null) gameLayer.hide()
        if (next.isEmpty()) padEditor.hide() else if (padEditor.isOpen) padEditor.update(next) else openPadEditor()
    }

    /** Open the power editor as soon as the home screen is in front, if that happens shortly. */
    fun editPads() {
        editBy = SystemClock.uptimeMillis() + EDIT_WAIT_MS
        openPadEditor()
    }

    private fun openPadEditor() {
        if (!added || !small || blocks.isEmpty() || SystemClock.uptimeMillis() > editBy) return
        editBy = 0L
        endGame()
        padEditor.show(blocks, screenW, screenH)
    }

    private fun cyclePad(b: Block) {
        spots = Pads.cycle(spots, b, PAD_TOLERANCE * density)
        ZunoPrefs.setPads(ctx, spots)
        setBlocks(found)
    }

    /** Game mode: Zuno Block only, and started from the home screen. */
    private fun startGame() {
        if (!small || blocks.isEmpty() || padEditor.isOpen) return
        bubble.hide()
        performer.reset()
        syncAct()
        level = ZunoPrefs.arenaLevel(ctx)
        checkYesterday()
        // Our own windows turning active must not read as the home screen going away.
        BlockBus.editing = true
        gameLayer.remove()
        arena.show(screenW, screenH)
        motion.placeOnFloor(screenW / 2f)
        between(ctx.getString(R.string.arena_level, level), goalText(), R.string.arena_start)
        raisePet()
    }

    private fun goalText() = ctx.getString(R.string.arena_goal, ArenaLevels.target(level), StarGame.ROUND_S.toInt())

    /** Windows stack in the order added, and he has to be on top of the game screen and the stars. */
    private fun raisePet() {
        view.post {
            if (added && arena.isOpen) {
                wm.removeViewImmediate(view)
                wm.addView(view, lp)
            }
        }
    }

    /** A card between levels: no round runs and nothing is solid until its button is pressed. */
    private fun between(title: String, text: String, go: Int) {
        if (game != null) leaveRound()
        gameLayer.remove()
        motion.setBlocks(emptyList())
        motion.placeOnFloor(motion.x)
        motion.canWalk = false
        arena.showCard(title, text, go)
    }

    /** A fresh scatter of icons and 30 s to reach this level's score. */
    private fun startLevel() {
        if (!arena.isOpen) return
        val next = ArenaLevels.make(screenW.toFloat(), floorY.toFloat(), density)
        val target = ArenaLevels.target(level)
        arena.setLevel(next, ctx.getString(R.string.arena_banner, level, target))
        motion.setBlocks(next)
        val round = StarGame(density, screenW.toFloat(), floorY.toFloat(), next, midX(), midY(), target = target)
        game = round
        motion.onBlockHit = round::hitBlock
        motion.onFloorHit = round::hitFloor
        motion.canWalk = false
        // Always slingshot in a round: dragging would let him be carried to the stars.
        view.sling = sling
        gameLayer.setBlocks(next)
        gameLayer.show(round, screenW, screenH)
        raisePet()
        wake()
    }

    private fun levelWon(score: Int) {
        val r = payRound(score)
        val done = level
        level++
        ZunoPrefs.setArenaLevel(ctx, level)
        val lines = mutableListOf(
            ctx.getString(R.string.game_score, r.score),
            if (r.newBest) ctx.getString(R.string.game_new_best) else ctx.getString(R.string.game_best, r.best),
            when {
                r.earned > 0 -> ctx.getString(if (r.doubled) R.string.game_earned_double else R.string.game_earned, r.earned)
                else -> ctx.getString(R.string.game_practice_note, StarBank.PAID_ROUNDS)
            },
            ctx.getString(R.string.game_bank, r.stars),
            ctx.getString(R.string.arena_next, level, goalText()),
        )
        if (done % ArenaLevels.BREAK_AT == 0) lines.add(ctx.getString(R.string.arena_break, done))
        between(ctx.getString(R.string.arena_won, done), lines.joinToString("\n"), R.string.arena_next_go)
    }

    private fun levelLost(score: Int) {
        between(ctx.getString(R.string.arena_lost), ctx.getString(R.string.arena_lost_text, level, score, ArenaLevels.target(level)), R.string.arena_retry)
    }

    private fun endGame() {
        if (game != null) leaveRound()
        gameLayer.hide()
        if (!arena.isOpen) return
        arena.hide()
        BlockBus.editing = false
        motion.setBlocks(blocks)
        gameLayer.setBlocks(blocks)
        motion.placeOnFloor(midX() - sheet.frameW / 2f)
    }

    /** Back to normal play; the layer may stay up a moment with the result. */
    private fun leaveRound() {
        game = null
        motion.onBlockHit = {}
        motion.onFloorHit = {}
        motion.canWalk = performer.act == ScrollAct.None
        if (!slingshot) view.sling = null
        aimLayer.hide()
    }

    /** Read off the main thread as the round starts; it has the whole round to finish. */
    private fun checkYesterday() {
        underGoalYesterday = false
        if (!UsagePermission.has(ctx)) return
        thread {
            val yesterday = LocalDate.now().toEpochDay() - 1
            val used = runCatching { UsageDays.forDay(ctx, yesterday).totalMs }.getOrNull() ?: return@thread
            // Nothing recorded at all means no data, not a good day.
            underGoalYesterday = used in 1..ZunoPrefs.goalFor(ctx, yesterday) * 60_000L
        }
    }

    private fun payRound(score: Int): RoundResult {
        val today = LocalDate.now().toEpochDay()
        val (wallet, result) = StarBank.settle(ZunoPrefs.starWallet(ctx), score, today, underGoalYesterday)
        ZunoPrefs.setStarWallet(ctx, wallet)
        return result
    }

    private fun midX() = motion.x + sheet.frameW / 2f

    private fun midY() = motion.y + sheet.frameH / 2f

    fun setMood(mood: Mood) {
        view.mood = mood
        motion.canWalk = !arena.isOpen && !bubble.isOpen && performer.act == ScrollAct.None
        motion.speedScale = when (mood) {
            Mood.LowBattery -> 0.5f
            Mood.Zombie -> 0.4f
            Mood.Sleepy -> 0.5f
            Mood.Exhausted -> 0.7f
            Mood.Sad -> 0.8f
            else -> 1f
        }
        view.invalidate()
    }

    fun onConfigChanged() {
        bubble.hide()
        padEditor.hide()
        endGame()
        gameLayer.remove()
        // Rebuilt at the new screen size by the next finger move, if the pull survives.
        aimLayer.hide()
        refreshBounds()
        applyPosition()
    }

    private fun tick(dt: Float) {
        val fromX = midX()
        val fromY = midY()
        motion.step(dt)
        game?.let { round ->
            val earned = round.step(dt, fromX, fromY, midX(), midY(), motion.behavior)
            gameLayer.update(dt, earned)
            when (round.state) {
                RoundState.Running -> {}
                RoundState.Won -> levelWon(round.score)
                RoundState.TimeUp -> levelLost(round.score)
                RoundState.Left -> endGame()
            }
        }
        stepEffects(dt)
        syncAct()
        view.advance(dt)
        applyPosition()
        view.invalidate()
    }

    private fun stepEffects(dt: Float) {
        val had = effects.alive
        val feet = motion.y + sheet.frameH - BODY_BOTTOM * cellDp * density
        effects.step(dt, midX(), midY(), feet, motion.behavior, ZunoPrefs.equipped(ctx, FxSlot.Trail), ZunoPrefs.equipped(ctx, FxSlot.Burst))
        if (had || effects.alive) gameLayer.showEffects(effects, screenW, screenH)
    }

    /** Swaps the view to the current scroll animation. The window grows to the full cell while one plays. */
    private fun syncAct() {
        val act = performer.act
        val next = if (act == ScrollAct.None) null else actSheets.getOrPut(act) {
            SpriteSheet.load(ctx, cellDp * density, actAsset(act), fullCell = true)
        }
        motion.canWalk = next == null && !arena.isOpen && !bubble.isOpen
        view.actMs = next?.let { min((performer.elapsed * 1000f).toInt(), if (act.onceMs != null) it.totalMs - 1 else Int.MAX_VALUE) } ?: 0
        if (view.actSheet === next) return
        view.actSheet = next
        lp.width = next?.frameW ?: sheet.frameW
        lp.height = next?.frameH ?: sheet.frameH
        lastX = Int.MIN_VALUE
        applyPosition()
        view.invalidate()
    }

    private fun actAsset(act: ScrollAct) = when (act) {
        ScrollAct.Up -> "scroll_up"
        ScrollAct.Down -> "scroll_down"
        ScrollAct.Peek -> "scroll_peek"
        ScrollAct.Spin -> "scroll_spin"
        ScrollAct.Fall -> "scroll_fall"
        ScrollAct.KnockedOut -> "scroll_ko"
        ScrollAct.GetUp -> "scroll_getup"
        ScrollAct.Watch, ScrollAct.None -> "scroll_watch"
    }

    private fun applyPosition() {
        var nx = motion.x.roundToInt()
        var ny = (motion.y + motion.hopOffset).roundToInt()
        view.actSheet?.let {
            // Same cell, wider crop: keep the feet where they are and the whole animation on screen.
            val k = cellDp * density
            nx = (nx - (SpriteSheet.WALK_CROP_X * k).roundToInt()).coerceIn(0, max(0, screenW - it.frameW))
            ny -= (SpriteSheet.WALK_CROP_Y * k).roundToInt()
        }
        if (nx == lastX && ny == lastY) return
        lastX = nx
        lastY = ny
        lp.x = nx
        lp.y = ny
        if (added) wm.updateViewLayout(view, lp)
    }

    private fun refreshBounds() {
        val w: Int
        val h: Int
        val nav: Int
        if (Build.VERSION.SDK_INT >= 30) {
            val m = wm.currentWindowMetrics
            w = m.bounds.width()
            h = m.bounds.height()
            nav = m.windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
        } else {
            val real = DisplayMetrics()
            val app = DisplayMetrics()
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(real)
            @Suppress("DEPRECATION") wm.defaultDisplay.getMetrics(app)
            w = real.widthPixels
            h = real.heightPixels
            nav = max(0, real.heightPixels - app.heightPixels)
        }
        motion.setSize(sheet.frameW, sheet.frameH)
        val k = cellDp * density
        motion.setBodyInsets(BODY_SIDE * k, BODY_TOP * k, BODY_BOTTOM * k)
        motion.setBounds(w, h - nav)
        screenW = w
        screenH = h
        floorY = h - nav
    }

    companion object {
        /** dp per sheet pixel: 0.5 -> 256px cell shows as 128dp, pet ~93dp tall. */
        private const val CELL_PX_DP = 0.5f
        /** An icon within this of a saved spot gets its power, dp. */
        private const val PAD_TOLERANCE = 24f
        private const val EDIT_WAIT_MS = 15_000L
        /** Seconds before a frame is due to ask for it, so the right screen refresh is not missed. */
        private const val FRAME_LEAD = 0.012f
        /** Aim dots, 0.05 s apart; longer among icons so the rebounds show. */
        private const val FREE_DOTS = 12
        private const val BLOCK_DOTS = 20
        private const val ROUND_DOTS = 10
        /** Livelier than Zuno Free, so he rattles between icons. */
        private const val BLOCK_BOUNCE = 0.55f
        /** Zuno Block: about the height of a home screen icon. */
        private const val SMALL_CELL_PX_DP = 0.32f
        /** Empty cell px around the walking body inside the cropped window. */
        private const val BODY_SIDE = 27f
        private const val BODY_TOP = 12f
        private const val BODY_BOTTOM = 4f
    }
}
