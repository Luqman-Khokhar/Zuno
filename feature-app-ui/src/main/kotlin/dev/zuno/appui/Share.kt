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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * M4 ships the card UI with sample data. Real weekly stats + bitmap export need :data history (M5),
 * so the actions are disabled and say why instead of faking a share.
 */
@Composable
fun ShareTab(ui: UiState) {
    // A real card needs a first full week behind it, and most of that week recorded.
    val real = ui.week?.takeIf { ui.daysTogether > 7 && it.days >= 4 }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var sampleGood by rememberSaveable { mutableStateOf(true) }
    val good = real?.good ?: sampleGood
    val ctx = LocalContext.current
    val bg = if (good) Color(0xFFFFE58A) else ZunoColors.Primary
    val ink = if (good) ZunoColors.Ink else ZunoColors.White
    val week = run {
        val end = LocalDate.now().minus(1, ChronoUnit.DAYS)
        val f = DateTimeFormatter.ofPattern("MMM d")
        "${end.minus(6, ChronoUnit.DAYS).format(f)}–${end.format(f)}".uppercase()
    }
    fun dur(ms: Long): String { val m = (ms / 60_000L).toInt(); return ctx.getString(R.string.share_h_dur, m / 60, m % 60) }
    val stats = if (real != null) listOf(dur(real.avgMs), "${real.daysOnGoal}", "${real.streak}")
        else if (good) listOf("2h 14m", "6", "4") else listOf("4h 51m", "2", "0")
    val titleRes = if (good) R.string.share_good_title else R.string.share_bad_title
    val lineText = if (real != null) {
        if (good) ctx.getString(R.string.share_real_good, real.daysOnGoal, real.days) else ctx.getString(R.string.share_real_bad, real.days - real.daysOnGoal, real.days)
    } else ctx.getString(if (good) R.string.share_good_line else R.string.share_bad_line)
    val petRes = if (good) R.drawable.zuno_normal else R.drawable.zuno_zombie
    fun card() = ShareCard.render(ctx, CardData(
        "${ctx.getString(R.string.share_card_head)} · $week", ctx.getString(titleRes), lineText,
        stats.zip(listOf(R.string.share_stat_avg, R.string.share_stat_days, R.string.share_stat_streak).map { ctx.getString(it) }),
        ctx.getString(R.string.share_card_foot), good, petRes,
    ))
    val labels = listOf(R.string.share_stat_avg, R.string.share_stat_days, R.string.share_stat_streak)

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.share_h1), style = display(28))
            if (real == null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WeekChip(R.string.share_good, good) { sampleGood = true }
                WeekChip(R.string.share_rough, !good) { sampleGood = false }
            }
        }
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 300.dp).fillMaxWidth().aspectRatio(300f / 490f)
                .clip(RoundedCornerShape(28.dp)).background(bg).padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${stringResource(R.string.share_card_head)} · $week", style = body(13, 700, ink), textAlign = TextAlign.Center)
            PetImage(petRes, 170, null, bob = false)
            Text(stringResource(titleRes), style = display(30, 800).copy(color = ink), textAlign = TextAlign.Center)
            Text(lineText, style = body(14, 400, ink), textAlign = TextAlign.Center)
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
        if (real == null) Text(stringResource(R.string.share_sample), style = body(13, 400, ZunoColors.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val chooser = stringResource(R.string.share_chooser)
            // Drawing and packing a 1080x1920 picture is too slow for the screen thread.
            fun export(save: Boolean) {
                busy = true
                scope.launch {
                    if (save && android.os.Build.VERSION.SDK_INT >= 29) {
                        val ok = withContext(Dispatchers.IO) { runCatching { ShareCard.save(ctx, card()) }.getOrDefault(false) }
                        Toast.makeText(ctx, if (ok) R.string.share_saved else R.string.share_save_failed, Toast.LENGTH_SHORT).show()
                    } else {
                        val uri = withContext(Dispatchers.IO) { runCatching { ShareCard.file(ctx, card()) }.getOrNull() }
                        if (uri == null) Toast.makeText(ctx, R.string.share_save_failed, Toast.LENGTH_SHORT).show()
                        else ShareCard.share(ctx, uri, chooser)
                    }
                    busy = false
                }
            }
            PrimaryButton(stringResource(R.string.share_btn_share), { export(save = false) }, Modifier.weight(1f), enabled = real != null && !busy)
            OutlineButton(stringResource(R.string.share_btn_save), { export(save = true) }, enabled = real != null && !busy)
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
