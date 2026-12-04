package dev.zuno.appui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.zuno.brain.BrainConfig
import dev.zuno.brain.Fx
import dev.zuno.brain.FxSlot
import dev.zuno.brain.Habits
import dev.zuno.brain.WeekSummary
import dev.zuno.data.CloseDaysWorker
import dev.zuno.data.DayCloser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import dev.zuno.brain.Mood
import dev.zuno.brain.MoodResolver
import dev.zuno.brain.PetStats
import dev.zuno.brain.Signals
import dev.zuno.overlay.OverlayService
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.brain.ScrollLimits
import dev.zuno.brain.ScrollSurfaces
import dev.zuno.signals.AppUsage
import dev.zuno.signals.BlockBus
import dev.zuno.signals.ScrollStore
import dev.zuno.signals.ScrollToday
import dev.zuno.signals.ScrollTracking
import dev.zuno.signals.SignalBus
import dev.zuno.signals.UsagePermission
import dev.zuno.signals.UsageTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScrollRow(val pkg: String, val label: String, val count: Int, val limit: Int, val reels: Boolean)

sealed interface TopApps {
    data object Loading : TopApps
    data object NoAccess : TopApps
    data object Error : TopApps
    data class Ready(val apps: List<AppUsage>) : TopApps
}

data class UiState(
    val name: String,
    val goalMin: Int,
    val onboarded: Boolean,
    val overlayGranted: Boolean,
    val usageGranted: Boolean,
    /** The accessibility switch is on and the user agreed to counting in the app. */
    val scrollOn: Boolean = false,
    val accessibilityOn: Boolean = false,
    val lowBatteryPct: Int = 5,
    val blockMode: Boolean = false,
    val slingshot: Boolean = false,
    val starBest: Int = 0,
    val starBank: Int = 0,
    val arenaLevel: Int = 1,
    val ownedFx: Set<Fx> = emptySet(),
    val trail: Fx? = null,
    val burst: Fx? = null,
    val notifGranted: Boolean,
    val batteryOk: Boolean,
    val petOut: Boolean,
    val closetPick: String,
    val daysTogether: Int,
    val topApps: TopApps = TopApps.Loading,
    val streak: Int = 0,
    val unlocked: Set<String> = emptySet(),
    /** Null until at least one closed day exists. */
    val week: WeekSummary? = null,
) {
    val config get() = BrainConfig(goalMin = goalMin, lowBatteryPct = lowBatteryPct)
}

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val bus = SignalBus(app)
    val signals: StateFlow<Signals> = bus.signals

    private val scrollStore = ScrollStore(app)
    private val _scrollToday = MutableStateFlow(ScrollToday(0, 0, emptyList()))
    val scrollToday: StateFlow<ScrollToday> = _scrollToday
    private var scrollPoll: kotlinx.coroutines.Job? = null
    private val _scrollRows = MutableStateFlow<List<ScrollRow>>(emptyList())
    val scrollRows: StateFlow<List<ScrollRow>> = _scrollRows

    private val _ui = MutableStateFlow(read())
    val ui: StateFlow<UiState> = _ui

    private fun read() = UiState(
        name = ZunoPrefs.name(app),
        goalMin = ZunoPrefs.goalMin(app),
        onboarded = ZunoPrefs.onboarded(app),
        overlayGranted = Settings.canDrawOverlays(app),
        usageGranted = UsagePermission.has(app),
        scrollOn = ScrollTracking.isEnabled(app) && ZunoPrefs.scrollConsent(app),
        accessibilityOn = ScrollTracking.isEnabled(app),
        lowBatteryPct = ZunoPrefs.lowBatteryPct(app),
        blockMode = ZunoPrefs.blockMode(app),
        slingshot = ZunoPrefs.slingshot(app),
        starBest = ZunoPrefs.starWallet(app).best,
        starBank = ZunoPrefs.starWallet(app).stars,
        arenaLevel = ZunoPrefs.arenaLevel(app),
        ownedFx = ZunoPrefs.ownedFx(app),
        trail = ZunoPrefs.equipped(app, FxSlot.Trail),
        burst = ZunoPrefs.equipped(app, FxSlot.Burst),
        notifGranted = PermissionLinks.notificationsGranted(app),
        batteryOk = PermissionLinks.batteryUnrestricted(app),
        petOut = OverlayService.running,
        closetPick = ZunoPrefs.closetPick(app),
        daysTogether = daysTogether(),
    )

    private fun daysTogether(): Int {
        val first = ZunoPrefs.firstRunMs(app)
        if (first == 0L) return 1
        // Calendar days: installed late last night, today is day 2.
        val start = Instant.ofEpochMilli(first).atZone(ZoneId.systemDefault()).toLocalDate()
        return ChronoUnit.DAYS.between(start, LocalDate.now()).toInt().coerceAtLeast(0) + 1
    }

    fun mood(s: Signals, u: UiState): Mood = MoodResolver.resolve(s, u.config)

    fun stats(s: Signals, u: UiState): PetStats = PetStats.derive(s, mood(s, u), u.config)

    /** Call from onStart: permissions can change while we were in system settings. */
    fun onStart() {
        // Back in the app: a power editor still up must close, so let the scanner see us as an ordinary screen.
        BlockBus.editing = false
        bus.start()
        scrollPoll?.cancel()
        scrollPoll = viewModelScope.launch {
            while (true) {
                _scrollToday.value = withContext(Dispatchers.IO) { scrollStore.today() }
                val on = ScrollTracking.isEnabled(app)
                _ui.update { it.copy(scrollOn = on && ZunoPrefs.scrollConsent(app), accessibilityOn = on) }
                loadScrollRows()
                kotlinx.coroutines.delay(5_000)
            }
        }
        CloseDaysWorker.schedule(app)
        refresh()
        if (!OverlayService.running && ZunoPrefs.petWanted(app) && Settings.canDrawOverlays(app)) {
            // restore, not start: opening the app must not cut a "hide him for 1 hour" short.
            OverlayService.restore(app)
            viewModelScope.launch {
                kotlinx.coroutines.delay(300)
                _ui.update { it.copy(petOut = OverlayService.running) }
            }
        }
    }

    fun onStop() {
        scrollPoll?.cancel()
        scrollPoll = null
        bus.stop()
    }

    fun loadScrollRows() {
        viewModelScope.launch(Dispatchers.IO) {
            val today = scrollStore.today().apps.associateBy { it.pkg }
            val pm = app.packageManager
            val rows = ScrollSurfaces.trackedPackages.mapNotNull { pkg ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrNull() ?: return@mapNotNull null
                val t = today[pkg]
                ScrollRow(pkg, label, ScrollLimits.count(pkg, t?.swipes ?: 0, t?.reels ?: 0), scrollStore.limit(pkg), ScrollLimits.usesReels(pkg))
            }.sortedBy { it.label.lowercase() }
            _scrollRows.value = rows
        }
    }

    fun setBlockMode(on: Boolean) {
        ZunoPrefs.setBlockMode(app, on)
        _ui.update { it.copy(blockMode = on) }
    }

    /** The editor lives on the home screen, so go there. */
    fun editPads() {
        OverlayService.editPads(app)
        app.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        _ui.update { it.copy(petOut = true) }
    }

    fun buyFx(item: Fx) {
        if (ZunoPrefs.buyFx(app, item)) readShop()
    }

    fun equipFx(slot: FxSlot, item: Fx?) {
        ZunoPrefs.equip(app, slot, item)
        readShop()
    }

    private fun readShop() {
        _ui.update {
            it.copy(
                starBank = ZunoPrefs.starWallet(app).stars, ownedFx = ZunoPrefs.ownedFx(app),
                trail = ZunoPrefs.equipped(app, FxSlot.Trail), burst = ZunoPrefs.equipped(app, FxSlot.Burst),
            )
        }
    }

    fun setSlingshot(on: Boolean) {
        ZunoPrefs.setSlingshot(app, on)
        _ui.update { it.copy(slingshot = on) }
    }

    fun setScrollLimit(pkg: String, n: Int) {
        scrollStore.setLimit(pkg, n)
        loadScrollRows()
    }

    fun refresh() {
        loadScrollRows()
        _ui.update { read().copy(topApps = it.topApps, streak = it.streak, unlocked = it.unlocked, week = it.week) }
        loadTopApps()
        loadHabits()
    }

    fun loadHabits() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                DayCloser.closeFinishedDays(app)
                val h = DayCloser.history(app)
                val today = LocalDate.now().toEpochDay()
                val w = Habits.week(h, today)
                _ui.update { it.copy(streak = Habits.streak(h, today), unlocked = Habits.unlocked(h, today), week = w.takeIf { x -> x.days > 0 }) }
            }
        }
    }

    fun loadTopApps() {
        if (!UsagePermission.has(app)) {
            _ui.update { it.copy(topApps = TopApps.NoAccess) }
            return
        }
        _ui.update { it.copy(topApps = TopApps.Loading) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { UsageTop.today(app, 3) } }
            _ui.update { it.copy(topApps = result.fold({ TopApps.Ready(it) }, { TopApps.Error })) }
        }
    }

    fun setName(n: String) {
        ZunoPrefs.setName(app, n)
        _ui.update { it.copy(name = ZunoPrefs.name(app)) }
    }

    fun setGoal(min: Int) {
        ZunoPrefs.setGoalMin(app, min)
        _ui.update { it.copy(goalMin = min) }
    }

    fun setLowBattery(pct: Int) {
        ZunoPrefs.setLowBatteryPct(app, pct)
        _ui.update { it.copy(lowBatteryPct = ZunoPrefs.lowBatteryPct(app)) }
    }

    fun setClosetPick(id: String) {
        ZunoPrefs.setClosetPick(app, id)
        _ui.update { it.copy(closetPick = id) }
    }

    fun finishOnboarding() {
        ZunoPrefs.setOnboarded(app)
        _ui.update { read().copy(topApps = it.topApps, streak = it.streak, unlocked = it.unlocked, week = it.week) }
    }

    fun setPetOut(out: Boolean) {
        if (out) OverlayService.start(app) else OverlayService.stop(app)
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            _ui.update { it.copy(petOut = OverlayService.running) }
        }
    }
}
