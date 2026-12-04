package dev.zuno.appui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.zuno.brain.Mood
import dev.zuno.brain.MoodCause
import dev.zuno.brain.MoodForecast
import dev.zuno.brain.ScrollLoad
import dev.zuno.brain.Signals
import dev.zuno.brain.Usage
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.overlay.moodWordRes
import dev.zuno.signals.AppUsage
import dev.zuno.signals.UsagePermission
import java.util.Calendar

private val appColors = listOf(Color(0xFFE5534B), Color(0xFF5ECF8B), Color(0xFF6FCF97))

@Composable
fun HomeTab(vm: AppViewModel, ui: UiState, s: Signals, onSettings: () -> Unit, onOem: () -> Unit, onScroll: () -> Unit) {
    val ctx = LocalContext.current
    var preview by rememberSaveable { mutableStateOf<Int?>(null) }
    val live = vm.mood(s, ui)
    val shown = preview?.let { Mood.entries[it] } ?: live
    val stats = vm.stats(s, ui)
    val rows by vm.scrollRows.collectAsState()
    // Without tracking the counts never move, so there is nothing to count down.
    val loads = if (ui.scrollOn) rows.map { ScrollLoad(it.pkg, it.count, it.limit) } else emptyList()
    val forecast = MoodForecast.of(s, loads, ui.config, Calendar.getInstance().get(Calendar.MINUTE))
    // The app furthest past its limit, named when scrolling is why he feels this way.
    val culprit = rows.filter { it.limit > 0 }.maxByOrNull { it.count.toFloat() / it.limit }
        .takeIf { preview == null && forecast.cause == MoodCause.Scroll }
    val why = when {
        culprit != null -> stringResource(R.string.why_scroll, culprit.label, culprit.count, stringResource(if (culprit.reels) R.string.scroll_unit_reels else R.string.scroll_unit_swipes), culprit.limit)
        shown == Mood.LowBattery -> if (preview == null) stringResource(R.string.why_low_battery, s.batteryPct) else stringResource(R.string.why_low_battery_preview)
        else -> stringResource(moodWhy(shown))
    }
    val word = stringResource(moodWordRes(shown))

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(stringResource(R.string.home_day_together, ui.daysTogether), style = body(13, 700, ZunoColors.Muted))
                Text(ui.name, style = display(28))
            }
            IconButton(
                onClick = onSettings,
                modifier = Modifier.size(48.dp).clip(CircleShape).background(ZunoColors.White),
            ) { Icon(ZunoIcons.Gear, stringResource(R.string.home_settings), tint = ZunoColors.Ink, modifier = Modifier.size(22.dp)) }
        }

        Card(radius = 24) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val cd = stringResource(R.string.home_pet_alt, ui.name, word)
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(ZunoColors.Bg)
                        .clickable(onClickLabel = stringResource(R.string.home_preview_desc), role = Role.Button) {
                            val next = ((preview ?: live.ordinal) + 1) % Mood.entries.size
                            preview = if (next == live.ordinal) null else next
                        }.padding(4.dp),
                ) { PetImage(moodArt(shown), 120, cd) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.home_feeling, word), style = display(22))
                    Text(why, style = body(14, 400, ZunoColors.Muted))
                    Text(
                        stringResource(if (preview == null) R.string.home_preview_hint else R.string.home_preview_active),
                        style = body(12, 700, ZunoColors.Accent),
                    )
                }
            }
        }

        MoodMeterCard(live, forecast, ui.config.usageGapMin, ui.config.nightEndHour, rows)

        if (!ui.petOut) PetInsideCard(ui, onOut = {
            if (ui.overlayGranted) vm.setPetOut(true)
            else PermissionLinks.openOverlay(ctx)
        })

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(R.string.stat_mood, stats.mood, ZunoColors.Accent, Modifier.weight(1f))
            StatCard(R.string.stat_energy, stats.energy, ZunoColors.Energy, Modifier.weight(1f))
            StatCard(R.string.stat_health, stats.health, ZunoColors.Health, Modifier.weight(1f))
        }

        ScreenTimeCard(vm, ui, s)

        ScrollCard(vm, ui, onScroll)

        Card(bg = ZunoColors.Cream, radius = 18) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(ZunoIcons.Flame, null, tint = ZunoColors.Streak, modifier = Modifier.size(26.dp))
                Column {
                    if (ui.streak > 0) {
                        Text(stringResource(R.string.home_streak_title, ui.streak), style = body(15, 700))
                        Text(
                            if (ui.streak < 7) pluralStringResource(R.plurals.home_streak_more, 7 - ui.streak, 7 - ui.streak) else stringResource(R.string.home_streak_done),
                            style = body(13, 400, ZunoColors.Muted),
                        )
                    } else {
                        Text(stringResource(R.string.home_streak_empty_title), style = body(15, 700))
                        Text(stringResource(R.string.home_streak_empty_body), style = body(13, 400, ZunoColors.Muted))
                    }
                }
            }
        }

        if (!ZunoPrefs.oemGuideSeen(ctx)) {
            Card(bg = ZunoColors.Soft, radius = 18) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.home_oem_title), style = body(15, 700))
                    Text(stringResource(R.string.home_oem_body), style = body(13, 400, ZunoColors.Muted))
                    TextButton(onClick = onOem, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.home_oem_cta), style = body(15, 700, ZunoColors.Primary))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollCard(vm: AppViewModel, ui: UiState, onScroll: () -> Unit) {
    val today by vm.scrollToday.collectAsState()
    val rows by vm.scrollRows.collectAsState()
    if (!ui.scrollOn) {
        Card(bg = ZunoColors.Soft, radius = 18) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.home_scroll_off_title), style = body(15, 700))
                Text(stringResource(R.string.home_scroll_off_body, ui.name), style = body(13, 400, ZunoColors.Muted))
                TextButton(onClick = onScroll, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.home_scroll_off_cta), style = body(15, 700, ZunoColors.Primary))
                }
            }
        }
        return
    }
    Card {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.home_scroll_title), style = body(15, 700))
            if (today.swipes == 0 && today.reels == 0) {
                Text(stringResource(R.string.home_scroll_empty), style = body(14, 400, ZunoColors.Muted))
            } else {
                Text(stringResource(R.string.home_scroll_reels, today.reels), style = display(26))
                Text(stringResource(R.string.home_scroll_swipes, today.swipes), style = body(13, 400, ZunoColors.Muted))
                rows.filter { it.count > 0 }.sortedByDescending { it.count }.forEach { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(r.label, style = body(14, 600), modifier = Modifier.weight(1f))
                        Text(
                            stringResource(R.string.home_scroll_row, r.count, stringResource(if (r.reels) R.string.scroll_unit_reels else R.string.scroll_unit_swipes)),
                            style = body(14, 700),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PetInsideCard(ui: UiState, onOut: () -> Unit) {
    Card(bg = ZunoColors.Cream, radius = 18) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.home_pet_off_title, ui.name), style = body(15, 700))
            Text(stringResource(R.string.home_pet_off_body), style = body(13, 400, ZunoColors.Muted))
            TextButton(onClick = onOut, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.home_pet_off_cta), style = body(15, 700, ZunoColors.Primary))
            }
        }
    }
}

@Composable
private fun StatCard(label: Int, value: Int, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(ZunoColors.White).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), style = body(13, 700))
        Text(value.toString(), style = display(24).copy(lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified))
        Bar(value / 100f, color, ZunoColors.Soft, 8)
    }
}

@Composable
private fun Bar(frac: Float, color: Color, track: Color, heightDp: Int) {
    Box(Modifier.fillMaxWidth().height(heightDp.dp).clip(RoundedCornerShape((heightDp / 2).dp)).background(track)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(heightDp.dp).clip(RoundedCornerShape((heightDp / 2).dp)).background(color))
    }
}

@Composable
private fun ScreenTimeCard(vm: AppViewModel, ui: UiState, s: Signals) {
    val ctx = LocalContext.current
    Card {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.home_screen_time), style = body(15, 700))
                Text(
                    stringResource(R.string.home_goal, "${ui.goalMin / 60}h" + if (ui.goalMin % 60 != 0) " ${ui.goalMin % 60}m" else ""),
                    style = body(13, 400, ZunoColors.Muted),
                )
            }
            val u = s.usage
            if (ui.usageGranted && u !is Usage.Available) {
                // Access is on; the first reading has just not landed yet.
                Text(stringResource(R.string.home_apps_loading), style = body(14, 400, ZunoColors.Muted))
                return@Column
            }
            if (!ui.usageGranted || u !is Usage.Available) {
                Text(stringResource(R.string.home_no_usage_title), style = display(22))
                Text(stringResource(R.string.home_no_usage_body, ui.name), style = body(14, 400, ZunoColors.Muted))
                TextButton(onClick = { PermissionLinks.openUsage(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.home_no_usage_cta), style = body(15, 700, ZunoColors.Primary))
                }
                return@Column
            }
            val min = (u.todayMs / 60_000L).toInt()
            Text(stringResource(R.string.home_time_value, min / 60, min % 60), style = display(30))
            Bar(min / ui.goalMin.toFloat(), ZunoColors.Primary, ZunoColors.Soft, 12)
            when (val t = ui.topApps) {
                TopApps.Loading -> Text(stringResource(R.string.home_apps_loading), style = body(14, 400, ZunoColors.Muted))
                TopApps.NoAccess -> {}
                TopApps.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_apps_error), style = body(14, 400, ZunoColors.Muted), modifier = Modifier.weight(1f))
                    TextButton(onClick = vm::loadTopApps, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.home_apps_retry), style = body(14, 700, ZunoColors.Primary))
                    }
                }
                is TopApps.Ready -> if (t.apps.isEmpty()) {
                    Text(stringResource(R.string.home_apps_empty), style = body(14, 400, ZunoColors.Muted))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        t.apps.forEachIndexed { i, a -> AppRow(a, appColors[i % appColors.size]) }
                        Text(stringResource(R.string.home_apps_partial), style = body(12, 400, ZunoColors.Muted2))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(a: AppUsage, color: Color) {
    val min = (a.ms / 60_000L).toInt()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(color))
        Text(a.label, style = body(14, 600), modifier = Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(if (min >= 60) "${min / 60}h ${min % 60}m" else "${min}m", style = body(14, 700))
    }
}
