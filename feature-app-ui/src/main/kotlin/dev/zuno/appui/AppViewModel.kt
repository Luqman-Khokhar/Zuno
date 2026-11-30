package dev.zuno.appui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.zuno.brain.BrainConfig
import dev.zuno.brain.Mood
import dev.zuno.brain.MoodResolver
import dev.zuno.brain.PetStats
import dev.zuno.brain.Signals
import dev.zuno.overlay.OverlayService
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.signals.AppUsage
import dev.zuno.signals.SignalBus
import dev.zuno.signals.UsagePermission
import dev.zuno.signals.UsageTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val petOut: Boolean,
    val closetPick: String,
    val daysTogether: Int,
    val topApps: TopApps = TopApps.Loading,
) {
    val config get() = BrainConfig(goalMin = goalMin)
}

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    private val bus = SignalBus(app)
    val signals: StateFlow<Signals> = bus.signals

    private val _ui = MutableStateFlow(read())
    val ui: StateFlow<UiState> = _ui

    private fun read() = UiState(
        name = ZunoPrefs.name(app),
        goalMin = ZunoPrefs.goalMin(app),
        onboarded = ZunoPrefs.onboarded(app),
        overlayGranted = Settings.canDrawOverlays(app),
        usageGranted = UsagePermission.has(app),
        petOut = OverlayService.running,
        closetPick = ZunoPrefs.closetPick(app),
        daysTogether = daysTogether(),
    )

    private fun daysTogether(): Int {
        val first = ZunoPrefs.firstRunMs(app)
        return if (first == 0L) 1 else ((System.currentTimeMillis() - first) / 86_400_000L).toInt() + 1
    }

    fun mood(s: Signals, u: UiState): Mood = MoodResolver.resolve(s, u.config)

    fun stats(s: Signals, u: UiState): PetStats = PetStats.derive(s, mood(s, u), u.config)

    /** Call from onStart: permissions can change while we were in system settings. */
    fun onStart() {
        bus.start()
        refresh()
    }

    fun onStop() = bus.stop()

    fun refresh() {
        _ui.update { read().copy(topApps = it.topApps) }
        loadTopApps()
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

    fun setClosetPick(id: String) {
        ZunoPrefs.setClosetPick(app, id)
        _ui.update { it.copy(closetPick = id) }
    }

    fun finishOnboarding() {
        ZunoPrefs.setOnboarded(app)
        _ui.update { read().copy(topApps = it.topApps) }
    }

    fun setPetOut(out: Boolean) {
        if (out) OverlayService.start(app) else OverlayService.stop(app)
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            _ui.update { it.copy(petOut = OverlayService.running) }
        }
    }
}
