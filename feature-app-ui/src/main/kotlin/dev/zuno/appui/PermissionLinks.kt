package dev.zuno.appui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import dev.zuno.signals.UsagePermission

/**
 * Android cannot grant these from inside an app: each toggle opens the system page for ZUNO as directly as
 * the OS allows (the exact page differs by Android version and phone maker), and state is re-read on return.
 */
object PermissionLinks {
    private fun pkg(ctx: Context) = Uri.parse("package:${ctx.packageName}")

    private fun start(ctx: Context, vararg intents: Intent) {
        for (i in intents) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
            }
        }
    }

    fun overlayGranted(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun notificationsGranted(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33) ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        else ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun batteryUnrestricted(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun openOverlay(ctx: Context) = start(
        ctx, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg(ctx)), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx)),
    )

    fun openUsage(ctx: Context) = start(
        ctx, UsagePermission.settingsIntent(ctx.packageName), UsagePermission.settingsIntent(),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx)),
    )

    fun openNotifications(ctx: Context) = start(
        ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx)),
    )

    fun openAccessibility(ctx: Context) = start(
        ctx, dev.zuno.signals.ScrollTracking.settingsIntent(),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx)),
    )

    fun openBattery(ctx: Context) = start(
        ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg(ctx)),
    )
}
