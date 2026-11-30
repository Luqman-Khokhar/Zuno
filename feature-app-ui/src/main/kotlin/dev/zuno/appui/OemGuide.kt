package dev.zuno.appui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.zuno.overlay.ZunoPrefs

/**
 * Component names change between ROM versions and are UNVERIFIED on real devices (see task.md).
 * Every launch is wrapped; the fallback is always the app-info page.
 */
object OemHelper {
    fun brand(): String = Build.MANUFACTURER.orEmpty().lowercase()

    private fun c(pkg: String, cls: String) = Intent().setComponent(ComponentName(pkg, cls))

    fun autostartIntents(): List<Intent> = when {
        brand().containsAny("xiaomi", "redmi", "poco") -> listOf(c("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))
        brand().containsAny("oppo", "realme", "oneplus") -> listOf(
            c("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            c("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
        )
        brand().containsAny("vivo", "iqoo") -> listOf(
            c("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            c("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
        )
        brand().containsAny("infinix", "tecno", "itel", "transsion") -> listOf(
            c("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            c("com.itel.autobootmanager", "com.itel.autobootmanager.activity.AutoBootMgrActivity"),
        )
        brand().containsAny("huawei", "honor") -> listOf(c("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"))
        else -> emptyList()
    }

    private fun String.containsAny(vararg k: String) = k.any { contains(it) }

    private fun tryStart(ctx: Context, intents: List<Intent>): Boolean {
        for (i in intents) {
            try {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    fun openAppInfo(ctx: Context) {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openAutostart(ctx: Context) {
        if (!tryStart(ctx, autostartIntents())) openAppInfo(ctx)
    }

    /** Settings list, not the policy-gated direct "ignore optimisations" prompt. */
    fun openBattery(ctx: Context) {
        if (!tryStart(ctx, listOf(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))) openAppInfo(ctx)
    }
}

@Composable
fun OemGuide(name: String, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val finish = { ZunoPrefs.setOemGuideSeen(ctx); onDone() }
    BackHandler(onBack = finish)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.oem_h1), style = display(32))
        PetImage(R.drawable.zuno_low_battery, 140, stringResource(R.string.alt_buddy), modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(stringResource(R.string.oem_intro, name), style = body(16, 400, ZunoColors.Muted))
        val b = OemHelper.brand()
        if (b.isNotBlank()) Text(stringResource(R.string.oem_brand, b.replaceFirstChar { it.uppercase() }), style = body(13, 700, ZunoColors.Accent))
        Card { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Step(1, R.string.oem_step_autostart)
            Step(2, R.string.oem_step_battery)
            Step(3, R.string.oem_step_lock)
        } }
        OutlineButton(stringResource(R.string.oem_open_autostart), { OemHelper.openAutostart(ctx) }, Modifier.fillMaxWidth())
        OutlineButton(stringResource(R.string.oem_open_battery), { OemHelper.openBattery(ctx) }, Modifier.fillMaxWidth())
        OutlineButton(stringResource(R.string.oem_open_app), { OemHelper.openAppInfo(ctx) }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.oem_unverified), style = body(12, 400, ZunoColors.Muted2))
        PrimaryButton(stringResource(R.string.oem_done), finish)
        TextButton(onClick = finish, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.oem_skip), style = body(16, 700, ZunoColors.Primary))
        }
    }
}

@Composable
private fun Step(n: Int, text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Text("$n", style = display(20), color = ZunoColors.Accent, modifier = Modifier.padding(top = 0.dp))
        Text(stringResource(text), style = body(15), modifier = Modifier.fillMaxWidth())
    }
}
