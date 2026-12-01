package dev.zuno.appui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.zuno.brain.ScrollLimits

@Composable
fun ScrollLimitsCard(rows: List<ScrollRow>, onSet: (String, Int) -> Unit) {
    var editing by remember { mutableStateOf<ScrollRow?>(null) }
    Card { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.scroll_h), style = body(15, 700))
        Text(stringResource(R.string.scroll_sub), style = body(13, 400, ZunoColors.Muted))
        if (rows.isEmpty()) {
            Text(stringResource(R.string.scroll_empty), style = body(13, 400, ZunoColors.Muted))
        }
        rows.forEach { r ->
            val unit = stringResource(if (r.reels) R.string.scroll_unit_reels else R.string.scroll_unit_swipes)
            Column(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { editing = r },
                verticalArrangement = Arrangement.Center,
            ) {
                Text(r.label, style = body(15, 700))
                Text(
                    if (r.limit > 0) stringResource(R.string.scroll_row, r.count, r.limit, unit)
                    else stringResource(R.string.scroll_row_off, r.count, unit),
                    style = body(13, 400, ZunoColors.Muted),
                )
            }
        }
    } }
    editing?.let { r ->
        LimitDialog(r, onDismiss = { editing = null }, onSave = { onSet(r.pkg, it); editing = null })
    }
}

@Composable
private fun LimitDialog(r: ScrollRow, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var value by remember { mutableIntStateOf(r.limit) }
    val step = ScrollLimits.step(r.pkg)
    val unit = stringResource(if (r.reels) R.string.scroll_unit_reels else R.string.scroll_unit_swipes)
    val less = stringResource(R.string.scroll_minus)
    val more = stringResource(R.string.scroll_plus)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZunoColors.White,
        title = { Text(stringResource(R.string.scroll_dialog_title, r.label), style = display(22)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.scroll_dialog_body, unit), style = body(14, 400, ZunoColors.Muted))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlineButton("−", { value = (value - step).coerceAtLeast(0) }, Modifier.semantics { contentDescription = less }.size(56.dp))
                    Text(if (value == 0) stringResource(R.string.scroll_off) else "$value", style = display(28))
                    OutlineButton("+", { value = (value + step).coerceAtMost(9999) }, Modifier.semantics { contentDescription = more }.size(56.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.scroll_save), style = body(16, 700, ZunoColors.Primary))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.scroll_cancel), style = body(16, 700, ZunoColors.Muted))
            }
        },
    )
}
