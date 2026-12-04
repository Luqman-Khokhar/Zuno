package dev.zuno.appui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.zuno.brain.Fx
import dev.zuno.brain.FxSlot

private fun nameOf(f: Fx) = when (f) {
    Fx.Sparkle -> R.string.fx_sparkle
    Fx.Comet -> R.string.fx_comet
    Fx.Rainbow -> R.string.fx_rainbow
    Fx.Dust -> R.string.fx_dust
    Fx.Hearts -> R.string.fx_hearts
    Fx.Fireworks -> R.string.fx_fireworks
}

/** Spend Star Hunt stars on flight trails and landing effects. */
@Composable
fun StarShopCard(ui: UiState, onBuy: (Fx) -> Unit, onEquip: (FxSlot, Fx?) -> Unit) {
    var asking by rememberSaveable { mutableStateOf<Fx?>(null) }
    Card { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.shop_h), style = body(16, 800))
            Text(stringResource(R.string.shop_bank, ui.starBank), style = body(15, 800, ZunoColors.Accent))
        }
        Text(stringResource(R.string.shop_sub), style = body(13, 400, ZunoColors.Muted))
        for (slot in FxSlot.values()) {
            Text(stringResource(if (slot == FxSlot.Trail) R.string.shop_trails else R.string.shop_bursts), style = body(14, 800))
            val on = if (slot == FxSlot.Trail) ui.trail else ui.burst
            for (f in Fx.values().filter { it.slot == slot }) {
                ShopRow(f, owned = f in ui.ownedFx, inUse = on == f, bank = ui.starBank, onBuy = { asking = f }) { onEquip(slot, if (on == f) null else f) }
            }
        }
    } }
    asking?.let { f ->
        AlertDialog(
            onDismissRequest = { asking = null },
            containerColor = ZunoColors.White,
            title = { Text(stringResource(nameOf(f)), style = display(22)) },
            text = { Text(stringResource(R.string.shop_confirm, f.price, ui.starBank - f.price), style = body(14, 400, ZunoColors.Muted)) },
            confirmButton = {
                TextButton(onClick = { asking = null; onBuy(f) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.shop_buy_yes), style = body(16, 700, ZunoColors.Primary))
                }
            },
            dismissButton = {
                TextButton(onClick = { asking = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.consent_not_now), style = body(16, 700, ZunoColors.Muted))
                }
            },
        )
    }
}

@Composable
private fun ShopRow(f: Fx, owned: Boolean, inUse: Boolean, bank: Int, onBuy: () -> Unit, onToggle: () -> Unit) {
    val name = stringResource(nameOf(f))
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = body(15, 700))
            val note = when {
                inUse -> stringResource(R.string.shop_in_use)
                owned -> stringResource(R.string.shop_owned)
                bank < f.price -> pluralStringResource(R.plurals.shop_need, f.price - bank, f.price - bank)
                else -> stringResource(R.string.shop_price, f.price)
            }
            Text(note, style = body(13, 400, ZunoColors.Muted))
        }
        val label = stringResource(
            when {
                inUse -> R.string.shop_take_off
                owned -> R.string.shop_use
                else -> R.string.shop_buy
            },
        )
        val spoken = stringResource(R.string.shop_action, label, name)
        OutlineButton(label, if (owned) onToggle else onBuy, Modifier.semantics { contentDescription = spoken }, enabled = owned || bank >= f.price)
    }
}
