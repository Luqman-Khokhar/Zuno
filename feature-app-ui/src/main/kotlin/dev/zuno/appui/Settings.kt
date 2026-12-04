package dev.zuno.appui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.zuno.signals.UsagePermission

@Composable
fun SettingsScreen(vm: AppViewModel, ui: UiState, onBack: () -> Unit, onOem: () -> Unit, onPermissions: () -> Unit, onScroll: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    var name by rememberSaveable { mutableStateOf(ui.name) }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(ZunoIcons.Back, stringResource(R.string.settings_back), tint = ZunoColors.Ink)
            }
            Text(stringResource(R.string.settings_h1), style = display(28))
        }

        Card { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_name), style = body(15, 700))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(14); if (it.isNotBlank()) vm.setName(it) },
                singleLine = true, textStyle = body(18, 700), shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZunoColors.Ink, unfocusedBorderColor = ZunoColors.Outline,
                    focusedContainerColor = ZunoColors.White, unfocusedContainerColor = ZunoColors.White,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            )
        } }

        Card { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_goal), style = body(15, 700))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val less = stringResource(R.string.goal_minus)
                val more = stringResource(R.string.goal_plus)
                OutlineButton("−", { vm.setGoal((ui.goalMin - 15).coerceAtLeast(30)) }, Modifier.semantics { contentDescription = less }.size(56.dp))
                Text(stringResource(R.string.goal_value, ui.goalMin / 60, ui.goalMin % 60), style = display(24))
                OutlineButton("+", { vm.setGoal((ui.goalMin + 15).coerceAtMost(720)) }, Modifier.semantics { contentDescription = more }.size(56.dp))
            }
        } }

        Card { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_low_battery), style = body(15, 700))
            Text(stringResource(R.string.settings_low_battery_sub), style = body(13, 400, ZunoColors.Muted))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val lower = stringResource(R.string.low_battery_minus)
                val higher = stringResource(R.string.low_battery_plus)
                OutlineButton("−", { vm.setLowBattery(ui.lowBatteryPct - 5) }, Modifier.semantics { contentDescription = lower }.size(56.dp), enabled = ui.lowBatteryPct > 5)
                Text(stringResource(R.string.percent_value, ui.lowBatteryPct), style = display(24))
                OutlineButton("+", { vm.setLowBattery(ui.lowBatteryPct + 5) }, Modifier.semantics { contentDescription = higher }.size(56.dp), enabled = ui.lowBatteryPct < 50)
            }
        } }

        PlayModeCard(ui, vm::setBlockMode, onScroll, vm::editPads)
        ThrowStyleCard(ui.slingshot, vm::setSlingshot)

        Card(Modifier.clickable(role = Role.Button, onClick = onScroll)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_scroll), style = body(15, 700), modifier = Modifier.weight(1f))
                Text(stringResource(if (ui.scrollOn) R.string.settings_scroll_on else R.string.settings_scroll_off), style = body(13, 700, ZunoColors.Accent))
            }
        }
        val scrollRows by vm.scrollRows.collectAsState()
        ScrollLimitsCard(scrollRows, vm::setScrollLimit)

        Card {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_pet), style = body(15, 700), modifier = Modifier.weight(1f))
                Switch(
                    checked = ui.petOut,
                    onCheckedChange = { want ->
                        if (want && !ui.overlayGranted) {
                            PermissionLinks.openOverlay(ctx)
                        } else vm.setPetOut(want)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = ZunoColors.Accent),
                )
            }
        }
        Card(Modifier.clickable(role = Role.Button, onClick = onPermissions)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_permissions), style = body(15, 700), modifier = Modifier.weight(1f))
                Text(stringResource(R.string.settings_permissions_count, permissionsOn(ui)), style = body(13, 700, ZunoColors.Accent))
            }
        }

        Card(Modifier.clickable(role = Role.Button, onClick = onOem)) {
            Column(Modifier.heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.settings_oem), style = body(15, 700))
                Text(stringResource(R.string.settings_oem_sub), style = body(13, 400, ZunoColors.Muted))
            }
        }
    }
}
