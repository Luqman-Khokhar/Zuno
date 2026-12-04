package dev.zuno.appui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Choice between Zuno Free and Zuno Block. Block needs its own yes, and the accessibility switch. */
@Composable
fun PlayModeCard(ui: UiState, onMode: (Boolean) -> Unit, onAccessibility: () -> Unit, onPads: () -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Card { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.mode_h), style = body(15, 700))
        ModeRow(stringResource(R.string.mode_free), stringResource(R.string.mode_free_sub), !ui.blockMode) { onMode(false) }
        ModeRow(stringResource(R.string.mode_block), stringResource(R.string.mode_block_sub), ui.blockMode) { if (!ui.blockMode) asking = true }
        if (ui.blockMode && (ui.starBest > 0 || ui.arenaLevel > 1)) {
            Text(stringResource(R.string.mode_stars, ui.starBest, ui.starBank, ui.arenaLevel), style = body(13, 700, ZunoColors.Accent))
        }
        if (ui.blockMode && ui.accessibilityOn && ui.overlayGranted) {
            TextButton(onClick = onPads, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.mode_pads), style = body(14, 700, ZunoColors.Primary))
            }
            Text(stringResource(R.string.mode_pads_sub), style = body(13, 400, ZunoColors.Muted))
        }
        if (ui.blockMode && !ui.accessibilityOn) {
            TextButton(onClick = onAccessibility, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.mode_needs_access), style = body(14, 700, ZunoColors.Primary))
            }
        }
    } }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            containerColor = ZunoColors.White,
            title = { Text(stringResource(R.string.mode_block), style = display(22)) },
            text = { Text(stringResource(R.string.mode_block_disclosure), style = body(14, 400, ZunoColors.Muted)) },
            confirmButton = {
                TextButton(onClick = { asking = false; onMode(true); if (!ui.accessibilityOn) onAccessibility() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.mode_agree), style = body(16, 700, ZunoColors.Primary))
                }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.consent_not_now), style = body(16, 700, ZunoColors.Muted))
                }
            },
        )
    }
}

/** Flick or slingshot, in both play modes. */
@Composable
fun ThrowStyleCard(slingshot: Boolean, onSet: (Boolean) -> Unit) {
    Card { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.throw_h), style = body(15, 700))
        ModeRow(stringResource(R.string.throw_flick), stringResource(R.string.throw_flick_sub), !slingshot) { onSet(false) }
        ModeRow(stringResource(R.string.throw_sling), stringResource(R.string.throw_sling_sub), slingshot) { onSet(true) }
    } }
}

@Composable
private fun ModeRow(title: String, sub: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = ZunoColors.Accent))
        Column {
            Text(title, style = body(15, 700))
            Text(sub, style = body(13, 400, ZunoColors.Muted))
        }
    }
}
