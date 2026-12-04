package dev.zuno.appui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.zuno.brain.Fx
import dev.zuno.brain.FxSlot

private data class ClosetItem(val id: String, val name: Int, val note: Int, val open: Boolean, val art: Int)

// Locked items are opened by habits (see Habits.unlocked); art is a stand-in until outfit sprites exist.
private fun ClosetItem.withUnlocks(u: Set<String>) = if (!open && id in u) copy(open = true, note = R.string.item_unlocked, art = R.drawable.zuno_normal) else this

private val items = listOf(
    ClosetItem("none", R.string.item_none, R.string.item_none_note, true, R.drawable.zuno_normal),
    ClosetItem("cap", R.string.item_cap, R.string.item_unlocked, true, R.drawable.zuno_sleepy),
    ClosetItem("band", R.string.item_band, R.string.item_unlocked, true, R.drawable.zuno_normal),
    ClosetItem("shades", R.string.item_shades, R.string.item_shades_req, false, 0),
    ClosetItem("scarf", R.string.item_scarf, R.string.item_scarf_req, false, 0),
    ClosetItem("hoodie", R.string.item_hoodie, R.string.item_hoodie_req, false, 0),
    ClosetItem("crown", R.string.item_crown, R.string.item_crown_req, false, 0),
    ClosetItem("eid", R.string.item_eid, R.string.item_eid_req, false, 0),
    ClosetItem("cape", R.string.item_cape, R.string.item_cape_req, false, 0),
)

@Composable
fun ClosetTab(ui: UiState, onPick: (String) -> Unit, onBuy: (Fx) -> Unit, onEquip: (FxSlot, Fx?) -> Unit) {
    val items = items.map { it.withUnlocks(ui.unlocked) }
    val cur = items.firstOrNull { it.id == ui.closetPick && it.open } ?: items.first()
    val wearing = if (cur.id == "none") stringResource(R.string.closet_wearing_none) else stringResource(cur.name).lowercase()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.closet_h1), style = display(28))
        Card(radius = 24) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PetImage(cur.art, 170, stringResource(R.string.closet_wearing, wearing))
                Text(stringResource(R.string.closet_wearing, wearing), style = body(15, 700))
                Text(stringResource(R.string.closet_sub), style = body(13, 400, ZunoColors.Muted))
                Text(stringResource(R.string.closet_art_note), style = body(12, 400, ZunoColors.Muted2))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.closet_items), style = body(16, 800))
            Text(stringResource(R.string.closet_count, items.count { it.open } - 1), style = body(13, 400, ZunoColors.Muted))
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in items.chunked(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (it in row) ItemCell(it, it.id == cur.id, Modifier.weight(1f)) { if (it.open) onPick(it.id) }
                }
            }
        }
        StarShopCard(ui, onBuy, onEquip)
    }
}

@Composable
private fun ItemCell(it: ClosetItem, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val bg = if (on) ZunoColors.Primary else if (it.open) ZunoColors.White else ZunoColors.Soft
    val ink = if (on) ZunoColors.White else if (it.open) ZunoColors.Ink else ZunoColors.Muted
    val border = if (on) ZunoColors.Primary else if (it.open) ZunoColors.Outline else ZunoColors.Dashed
    val note = if (it.open) stringResource(it.note) else stringResource(R.string.closet_locked, stringResource(it.note))
    Column(
        modifier.heightIn(min = 92.dp).clip(shape).background(bg).border(2.dp, border, shape)
            .semantics { selected = on }
            .clickable(enabled = it.open, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(it.name), style = body(14, 800, ink), textAlign = TextAlign.Center)
        Text(note, style = body(12, 600, ink), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}
