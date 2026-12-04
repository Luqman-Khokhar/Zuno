package dev.zuno.overlay

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import dev.zuno.brain.HideRules
import dev.zuno.brain.Mood
import dev.zuno.brain.PetStats
import dev.zuno.brain.MoodResolver
import dev.zuno.brain.Signals
import dev.zuno.brain.Usage
import dev.zuno.signals.BlockBus
import dev.zuno.signals.FrontApp
import dev.zuno.signals.ScrollBus
import dev.zuno.signals.SignalBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class OverlayService : Service() {

    private var overlay: PetOverlay? = null
    private var mood = Mood.Normal
    private var awake = false
    private var unwatchMode: (() -> Unit)? = null
    private var unwatchPet: (() -> Unit)? = null
    private var signals = Signals()
    private var autoHidden = false
    private var frontPoll: Job? = null
    private val frontApp by lazy { FrontApp(this) }
    private val edgeTab by lazy { EdgeTab(this) { endNap() } }
    private val handler = Handler(Looper.getMainLooper())
    private val napOver = Runnable { applyVisibility() }
    private lateinit var bus: SignalBus
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> pauseAll()
                Intent.ACTION_USER_PRESENT -> resumeAll()
                Intent.ACTION_SCREEN_ON ->
                    if (!getSystemService(KeyguardManager::class.java).isKeyguardLocked) resumeAll()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        bus = SignalBus(this)
        overlay = newOverlay()
        unwatchMode = ZunoPrefs.watchPlay(this) { changeMode() }
        scope.launch {
            bus.signals.collect {
                signals = it
                applyMood()
            }
        }
        unwatchPet = ZunoPrefs.watchPet(this) { applyMood() }
        scope.launch { ScrollBus.swipes.collect { overlay?.onSwipe(it.dir, it.newSwipe) } }
        scope.launch { BlockBus.blocks.collect { overlay?.setBlocks(if (ZunoPrefs.blockMode(this@OverlayService)) it else emptyList()) } }
        if (getSystemService(PowerManager::class.java).isInteractive) resumeAll()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(screenReceiver, filter)
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ZunoPrefs.setPetWanted(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        // The app asked for him: any nap or auto-hide is judged afresh.
        if (intent != null) applyVisibility()
        if (intent?.action == ACTION_EDIT_PADS) overlay?.editPads()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.onConfigChanged()
        if (awake) checkFront()
    }

    override fun onDestroy() {
        running = false
        runCatching { unregisterReceiver(screenReceiver) }
        scope.cancel()
        unwatchMode?.invoke()
        unwatchPet?.invoke()
        BlockBus.wanted = false
        handler.removeCallbacks(napOver)
        if (overlay != null) edgeTab.hide()
        if (::bus.isInitialized) bus.stop()
        overlay?.hide()
        overlay = null
        super.onDestroy()
    }

    private fun newOverlay() = PetOverlay(this, ZunoPrefs.blockMode(this), ZunoPrefs.slingshot(this)).also {
        it.status = ::petStatus
        it.onHideAsked = ::startNap
        it.show()
    }

    /** Mood and notification from the latest signals and settings. */
    private fun applyMood() {
        mood = MoodResolver.resolve(signals, ZunoPrefs.brainConfig(this))
        overlay?.setMood(mood)
        updateNotification(signals, mood)
    }

    private fun petStatus(): PetStatus {
        val config = ZunoPrefs.brainConfig(this)
        val today = (signals.usage as? Usage.Available)?.let { (it.todayMs / 60_000L).toInt() }
        return PetStatus(ZunoPrefs.name(this), mood, PetStats.derive(signals, mood, config), today)
    }

    private fun startNap() {
        ZunoPrefs.setHiddenUntil(this, System.currentTimeMillis() + HideRules.NAP_MS)
        applyVisibility()
    }

    private fun endNap() {
        ZunoPrefs.setHiddenUntil(this, 0L)
        applyVisibility()
    }

    /** One place decides whether he, the edge tab and the icon scanner are on. */
    private fun applyVisibility() {
        val pet = overlay ?: return
        val napLeft = HideRules.napLeft(ZunoPrefs.hiddenUntil(this), System.currentTimeMillis())
        val hidden = napLeft > 0 || autoHidden
        pet.setHidden(hidden)
        if (awake && !hidden) pet.resume()
        if (awake && napLeft > 0 && !autoHidden) edgeTab.show() else edgeTab.hide()
        BlockBus.wanted = awake && !hidden && ZunoPrefs.blockMode(this)
        handler.removeCallbacks(napOver)
        if (awake && napLeft > 0) handler.postDelayed(napOver, napLeft)
    }

    /** Full-screen video and games: get out of the way, come back afterwards. */
    private fun checkFront() {
        frontPoll?.cancel()
        frontPoll = scope.launch {
            while (true) {
                // Without the permission our windows are gone and adding more would crash.
                if (!Settings.canDrawOverlays(this@OverlayService)) {
                    stopSelf()
                    break
                }
                val game = withContext(Dispatchers.IO) { runCatching { frontApp.isGame() }.getOrDefault(false) }
                val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                val hide = HideRules.autoHide(landscape, resources.configuration.smallestScreenWidthDp, game)
                if (hide != autoHidden) {
                    autoHidden = hide
                    applyVisibility()
                }
                delay(FRONT_POLL_MS)
            }
        }
    }

    /** Play mode and throw style are fixed when the pet is built, so he is rebuilt. */
    private fun changeMode() {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        overlay?.hide()
        overlay = newOverlay().also {
            it.setMood(mood)
            if (ZunoPrefs.blockMode(this)) it.setBlocks(BlockBus.blocks.value)
        }
        if (awake) resumeAll() else applyVisibility()
    }

    private fun resumeAll() {
        awake = true
        bus.start()
        applyVisibility()
        checkFront()
    }

    private fun pauseAll() {
        awake = false
        frontPoll?.cancel()
        overlay?.pause()
        applyVisibility()
        bus.stop()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private var lastNotifText = ""

    private fun updateNotification(s: Signals, mood: Mood) {
        val title = getString(R.string.notif_title, ZunoPrefs.name(this), getString(moodWordRes(mood)))
        val u = s.usage
        val body = if (u is Usage.Available) {
            val min = (u.todayMs / 60_000L).toInt()
            getString(R.string.notif_body_usage, "${min / 60}h ${min % 60}m", s.batteryPct)
        } else {
            getString(R.string.notif_body_battery, s.batteryPct)
        }
        if (title + body == lastNotifText) return
        lastNotifText = title + body
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, text: String): Notification {
        val open = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_zuno)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_stat_zuno), getString(R.string.notif_action_stop), stop).build())
            .build()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val n = buildNotification(getString(R.string.notif_title, ZunoPrefs.name(this), getString(moodWordRes(Mood.Normal))), getString(R.string.notif_body_starting))
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, n)
    }

    companion object {
        private const val CHANNEL_ID = "zuno_pet"
        private const val NOTIF_ID = 1
        private const val FRONT_POLL_MS = 2_000L
        private const val ACTION_STOP = "dev.zuno.overlay.STOP"
        private const val ACTION_EDIT_PADS = "dev.zuno.overlay.EDIT_PADS"

        @Volatile
        var running = false
            private set

        fun start(ctx: Context) {
            ZunoPrefs.setPetWanted(ctx, true)
            ZunoPrefs.setHiddenUntil(ctx, 0L)
            ctx.startForegroundService(Intent(ctx, OverlayService::class.java))
        }

        /** Lets him out if needed and opens the power editor once the home screen shows. */
        fun editPads(ctx: Context) {
            ZunoPrefs.setPetWanted(ctx, true)
            ZunoPrefs.setHiddenUntil(ctx, 0L)
            ctx.startForegroundService(Intent(ctx, OverlayService::class.java).setAction(ACTION_EDIT_PADS))
        }

        /** Brings back a pet the user left out, if the system still lets us. */
        fun restore(ctx: Context) {
            if (running || !ZunoPrefs.petWanted(ctx) || !Settings.canDrawOverlays(ctx)) return
            runCatching { ctx.startForegroundService(Intent(ctx, OverlayService::class.java)) }
        }

        fun stop(ctx: Context) {
            ZunoPrefs.setPetWanted(ctx, false)
            ZunoPrefs.setHiddenUntil(ctx, 0L)
            ctx.stopService(Intent(ctx, OverlayService::class.java))
        }
    }
}
