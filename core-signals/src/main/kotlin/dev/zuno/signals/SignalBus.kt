package dev.zuno.signals

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import dev.zuno.brain.Signals
import dev.zuno.brain.Usage
import dev.zuno.brain.UsageMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Only module that touches Android signal APIs. Receivers and polling live only between
 * start() and stop() (screen on). [usageGapMs] ends a continuous-use block.
 */
class SignalBus(private val ctx: Context, private val usageGapMs: Long = 5 * 60_000L) {

    private val state = MutableStateFlow(Signals())
    val signals: StateFlow<Signals> = state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val usageReader by lazy { UsageReader(ctx) }
    private var pollJob: Job? = null
    private var scrollJob: Job? = null
    private val scrollStore by lazy { ScrollStore(ctx) }
    private var started = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh(intent)
    }

    fun start() {
        if (started) return
        started = true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        refresh(ctx.registerReceiver(receiver, filter))
        pollJob = scope.launch {
            while (isActive) {
                pollUsage()
                delay(POLL_MS)
            }
        }
        scrollJob = scope.launch {
            while (isActive) {
                val r = runCatching { scrollStore.ratioToday() }.getOrDefault(0f)
                state.update { it.copy(scrollRatio = r) }
                delay(SCROLL_POLL_MS)
            }
        }
    }

    fun stop() {
        if (!started) return
        started = false
        pollJob?.cancel()
        pollJob = null
        scrollJob?.cancel()
        scrollJob = null
        runCatching { ctx.unregisterReceiver(receiver) }
    }

    private fun pollUsage() {
        val usage: Usage = if (UsagePermission.has(ctx)) {
            runCatching {
                val now = System.currentTimeMillis()
                UsageMath.compute(usageReader.sessionsToday(now), now, usageGapMs)
            }.getOrDefault(Usage.Unavailable)
        } else {
            Usage.Unavailable
        }
        state.update { it.copy(usage = usage) }
    }

    private fun refresh(batteryIntent: Intent?) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        state.update { cur ->
            var next = cur.copy(hour = hour)
            if (batteryIntent != null && batteryIntent.hasExtra(BatteryManager.EXTRA_LEVEL)) {
                val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                next = next.copy(
                    batteryPct = if (level >= 0 && scale > 0) level * 100 / scale else cur.batteryPct,
                    charging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL,
                    tempC = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, (cur.tempC * 10).toInt()) / 10f,
                )
            }
            next
        }
    }

    private companion object {
        const val POLL_MS = 60_000L
        const val SCROLL_POLL_MS = 5_000L
    }
}
