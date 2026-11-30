package dev.zuno.signals

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings

object UsagePermission {
    /** No result callback exists for this grant: re-check in onResume. */
    fun has(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun settingsIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    /** API 29+ can jump straight to this app's switch; older versions show the full list. */
    fun settingsIntent(pkg: String): Intent =
        if (Build.VERSION.SDK_INT >= 29) settingsIntent().setData(android.net.Uri.parse("package:$pkg")) else settingsIntent()
}
