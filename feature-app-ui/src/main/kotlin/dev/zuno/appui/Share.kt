package dev.zuno.appui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * M4 ships the card UI with sample data. Real weekly stats + bitmap export need :data history (M5),
 * so the actions are disabled and say why instead of faking a share.
 */
@Composable
fun ShareTab() {
    var good by rememberSaveable { mutableStateOf(true) }
    val bg = if (good) Color(0xFFFFE58A) else ZunoColors.Primary
    val ink = if (good) ZunoColors.Ink else ZunoColors.White
    val week = run {
        val end = LocalDate.now()
        val f = DateTimeFormatter.ofPattern("MMM d")
        "${end.minus(6, ChronoUnit.DAYS).format(f)}–${end.format(f)}".uppercase()
    }
    val stats = if (good) listOf("2h 14m", "6", "4") else listOf("4h 51m", "2", "0")
    val labels = listOf(R.string.share_stat_avg, R.string.share_stat_days, R.string.share_stat_streak)

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.share_h1), style = display(28))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WeekChip(R.string.share_good, good) { good = true }
                WeekChip(R.string.share_rough, !good) { good = false }
            }
        }
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 300.dp).fillMaxWidth().aspectRatio(300f / 490f)
                .clip(RoundedCornerShape(28.dp)).background(bg).padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${stringResource(R.string.share_card_head)} · $week", style = body(13, 700, ink), textAlign = TextAlign.Center)
            PetImage(if (good) R.drawable.zuno_normal else R.drawable.zuno_zombie, 170, null, bob = false)
            Text(stringResource(if (good) R.string.share_good_title else R.string.share_bad_title), style = display(30, 800).copy(color = ink), textAlign = TextAlign.Center)
            Text(stringResource(if (good) R.string.share_good_line else R.string.share_bad_line), style = body(14, 400, ink), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stats.forEachIndexed { i, v ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xB3FFFFFF)).padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(v, style = display(20), textAlign = TextAlign.Center)
                        Text(stringResource(labels[i]), style = body(11, 700), textAlign = TextAlign.Center)
                    }
                }
            }
            Box(Modifier.weight(1f))
            Text(stringResource(R.string.share_card_foot), style = body(12, 800, ink))
        }
        Text(stringResource(R.string.share_sample), style = body(13, 400, ZunoColors.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.share_btn_share), {}, Modifier.weight(1f), enabled = false)
            OutlineButton(stringResource(R.string.share_btn_save), {}, enabled = false)
        }
    }
}

@Composable
private fun WeekChip(label: Int, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Text(
        stringResource(label),
        style = body(13, 700, if (on) ZunoColors.White else ZunoColors.Primary),
        modifier = Modifier.heightIn(min = 44.dp).clip(shape)
            .background(if (on) ZunoColors.Primary else ZunoColors.White)
            .border(2.dp, if (on) ZunoColors.Primary else ZunoColors.Outline, shape)
            .semantics { selected = on }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}
