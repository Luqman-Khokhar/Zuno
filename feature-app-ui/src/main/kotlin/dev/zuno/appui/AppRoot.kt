package dev.zuno.appui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zuno.overlay.OverlayService
import dev.zuno.overlay.ZunoPrefs

private enum class Overlay { None, Settings, Oem, Permissions, Consent }

@Composable
fun AppRoot(vm: AppViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val signals by vm.signals.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var overlay by rememberSaveable { mutableStateOf(Overlay.None) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var consentFromSettings by rememberSaveable { mutableStateOf(false) }

    fun complete() {
        overlay = Overlay.Oem
        vm.finishOnboarding()
        if (ui.overlayGranted) vm.setPetOut(true)
    }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { complete() }

    ZunoTheme {
        when {
            !ui.onboarded -> Onboarding(vm, ui, onFinish = {
                // A denied notification only hides the shade entry; start either way.
                if (Build.VERSION.SDK_INT >= 33 &&
                    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) notif.launch(Manifest.permission.POST_NOTIFICATIONS) else complete()
            })
            overlay == Overlay.Oem -> OemGuide(ui.name) { overlay = Overlay.None }
            overlay == Overlay.Consent -> ScrollConsent(ui, onBack = { overlay = if (consentFromSettings) Overlay.Settings else Overlay.None })
            overlay == Overlay.Permissions -> PermissionsScreen(ui, onBack = { overlay = Overlay.Settings })
            overlay == Overlay.Settings -> SettingsScreen(vm, ui, onBack = { overlay = Overlay.None }, onOem = { overlay = Overlay.Oem }, onPermissions = { overlay = Overlay.Permissions }, onScroll = { consentFromSettings = true; overlay = Overlay.Consent })
            else -> Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 12.dp)) {
                    when (tab) {
                        0 -> HomeTab(vm, ui, signals, onSettings = { overlay = Overlay.Settings }, onOem = { overlay = Overlay.Oem }, onScroll = { consentFromSettings = false; overlay = Overlay.Consent })
                        1 -> ClosetTab(ui, vm::setClosetPick, vm::buyFx, vm::equipFx)
                        else -> ShareTab(ui)
                    }
                }
                BottomBar(tab) { tab = it }
            }
        }
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(ZunoColors.White).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics { },
    ) {
        Tab(0, selected, R.string.tab_home, ZunoIcons.Home, ZunoIcons.HomeActive, onSelect, Modifier.weight(1f))
        Tab(1, selected, R.string.tab_closet, ZunoIcons.Closet, ZunoIcons.ClosetActive, onSelect, Modifier.weight(1f))
        Tab(2, selected, R.string.tab_share, ZunoIcons.Share, ZunoIcons.ShareActive, onSelect, Modifier.weight(1f))
    }
}

@Composable
private fun Tab(i: Int, selected: Int, label: Int, icon: ImageVector, active: ImageVector, onSelect: (Int) -> Unit, modifier: Modifier) {
    val on = i == selected
    val color = if (on) ZunoColors.Primary else ZunoColors.Muted2
    Column(
        modifier.heightIn(min = 52.dp).semantics { this.selected = on }.clickable(role = Role.Tab) { onSelect(i) },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(if (on) active else icon, null, tint = color, modifier = Modifier.size(24.dp))
        Text(stringResource(label), style = body(12, if (on) 800 else 700, color))
    }
}
