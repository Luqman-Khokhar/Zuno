package dev.zuno.signals

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import dev.zuno.brain.Signals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar

/** Only module that touches Android signal APIs. Receivers live only between start() and stop(). */
class SignalBus(private val ctx: Context) {

    private val state = MutableStateFlow(Signals())
    val signals: StateFlow<Signals> = state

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
        val sticky = ctx.registerReceiver(receiver, filter)
        refresh(sticky)
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { ctx.unregisterReceiver(receiver) }
    }

    private fun refresh(batteryIntent: Intent?) {
        val cur = state.value
        var next = cur.copy(hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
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
        state.value = next
    }
}
