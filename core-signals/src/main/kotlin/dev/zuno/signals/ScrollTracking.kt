package dev.zuno.signals

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Whether the user has switched the scroll counter on in Android's accessibility settings. */
object ScrollTracking {
    fun isEnabled(ctx: Context): Boolean {
        val raw = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(ctx.packageName, ScrollTrackerService::class.java.name)
        return raw.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun settingsIntent(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}
