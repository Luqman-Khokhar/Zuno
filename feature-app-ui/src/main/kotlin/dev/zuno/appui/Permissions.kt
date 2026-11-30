package dev.zuno.appui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private data class Perm(val title: Int, val why: Int, val on: Boolean, val onToggle: () -> Unit)

fun permissionsOn(ui: UiState): Int = listOf(ui.overlayGranted, ui.usageGranted, ui.notifGranted, ui.batteryOk).count { it }

@Composable
fun PermissionsScreen(ui: UiState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    var askedNotif by rememberSaveable { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val perms = listOf(
        Perm(R.string.perm_overlay, R.string.perm_overlay_why, ui.overlayGranted) { PermissionLinks.openOverlay(ctx) },
        Perm(R.string.perm_usage, R.string.perm_usage_why, ui.usageGranted) { PermissionLinks.openUsage(ctx) },
        Perm(R.string.perm_notif, R.string.perm_notif_why, ui.notifGranted) {
            // The system dialog only shows until the user denies twice; after that go to settings.
            if (Build.VERSION.SDK_INT >= 33 && !ui.notifGranted && !askedNotif) {
                askedNotif = true
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else PermissionLinks.openNotifications(ctx)
        },
        Perm(R.string.perm_battery, R.string.perm_battery_why, ui.batteryOk) { PermissionLinks.openBattery(ctx) },
    )
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(ZunoIcons.Back, stringResource(R.string.settings_back), tint = ZunoColors.Ink)
            }
            Text(stringResource(R.string.perm_h1), style = display(28))
        }
        Text(stringResource(R.string.perm_intro), style = body(14, 400, ZunoColors.Muted))
        for (p in perms) {
            val title = stringResource(p.title)
            Card {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = body(16, 700))
                        Text(stringResource(p.why), style = body(13, 400, ZunoColors.Muted))
                    }
                    // Android has no in-app grant or revoke: the switch opens ZUNO's system page and mirrors the real state.
                    Switch(
                        checked = p.on, onCheckedChange = { p.onToggle() },
                        modifier = Modifier.semantics { contentDescription = title },
                        colors = SwitchDefaults.colors(checkedTrackColor = ZunoColors.Accent),
                    )
                }
            }
        }
        Text(stringResource(R.string.perm_note), style = body(12, 400, ZunoColors.Muted2))
    }
}
