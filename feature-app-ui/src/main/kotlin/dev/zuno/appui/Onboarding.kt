package dev.zuno.appui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.zuno.signals.UsagePermission
import kotlinx.coroutines.launch

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun Onboarding(vm: AppViewModel, ui: UiState, onFinish: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(ui.name) }
    BackHandler(enabled = step > 0) { step-- }
    val ctx = LocalContext.current

    Column(
        Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (step > 0) StepBar(step)
        when (step) {
            0 -> Welcome(onNext = { step = 1 })
            1 -> NameStep(name, { name = it.take(14) }, onNext = { vm.setName(name); step = 2 })
            2 -> OverlayStep(granted = ui.overlayGranted, onAsk = {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }, onNext = { step = 3 })
            3 -> UsageStep(granted = ui.usageGranted, onConnect = {
                ctx.startActivity(UsagePermission.settingsIntent())
            }, onNext = { step = 4 })
            else -> GoalStep(ui.goalMin, onPick = vm::setGoal, name = name, onNext = onFinish)
        }
    }
}

@Composable
private fun ColumnScope.Welcome(onNext: () -> Unit) {
    var taps by rememberSaveable { mutableIntStateOf(0) }
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val lines = listOf(R.string.welcome_line_1, R.string.welcome_line_2, R.string.welcome_line_3, R.string.welcome_line_4)
    Spacer(Modifier.height(32.dp))
    Text(stringResource(R.string.app_name), style = display(22), color = ZunoColors.Accent, modifier = Modifier.align(Alignment.CenterHorizontally))
    Column(Modifier.fillMaxWidth().heightIn(min = 340.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        SpeechBubble(stringResource(lines[minOf(taps, lines.lastIndex)]))
        Box(
            Modifier.padding(top = 8.dp).size(240.dp).clip(RoundedCornerShape(24.dp))
                .clickable(onClickLabel = stringResource(R.string.tap_pet), role = Role.Button) {
                    taps++
                    scope.launch {
                        hop.animateTo(-70f, tween(250))
                        hop.animateTo(0f, tween(350))
                    }
                }
                .graphicsLayer { translationY = hop.value.dp.toPx() },
        ) {
            PetImage(R.drawable.zuno_normal, 240, stringResource(R.string.alt_buddy), bob = hop.value == 0f)
        }
        Box(Modifier.size(width = 150.dp, height = 14.dp).clip(CircleShape).background(ZunoColors.Track))
        Text(stringResource(R.string.welcome_taps, taps), style = body(13, 400, ZunoColors.Muted2), modifier = Modifier.padding(top = 6.dp))
    }
    Text(stringResource(R.string.welcome_h1), style = display(34), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text(stringResource(R.string.welcome_sub), style = body(16, 400, ZunoColors.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    PrimaryButton(stringResource(R.string.welcome_cta), onNext)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NameStep(name: String, onName: (String) -> Unit, onNext: () -> Unit) {
    Text(stringResource(R.string.name_h1), style = display(32))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PetImage(R.drawable.zuno_normal, 200, stringResource(R.string.alt_buddy))
        Box(Modifier.size(width = 120.dp, height = 12.dp).clip(CircleShape).background(ZunoColors.Track))
        Text(
            if (name.isBlank()) "…" else stringResource(R.string.name_hi, name.trim()),
            style = display(28, 700), color = ZunoColors.Accent, modifier = Modifier.heightIn(min = 40.dp).padding(top = 6.dp),
        )
    }
    Text(stringResource(R.string.name_label), style = body(15, 700))
    OutlinedTextField(
        value = name, onValueChange = onName, singleLine = true,
        textStyle = body(18, 700),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZunoColors.Ink, unfocusedBorderColor = ZunoColors.Ink,
            focusedContainerColor = ZunoColors.White, unfocusedContainerColor = ZunoColors.White,
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in listOf("Buddy", "Bubu", "Pixel", "Antu")) {
            Text(
                c, style = body(15, 700, ZunoColors.Primary),
                modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
                    .border(2.dp, ZunoColors.Outline, RoundedCornerShape(22.dp)).background(ZunoColors.White)
                    .clickable(role = Role.Button) { onName(c) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    PrimaryButton(stringResource(R.string.name_cta), onNext, enabled = name.isNotBlank())
}

@Composable
private fun OverlayStep(granted: Boolean, onAsk: () -> Unit, onNext: () -> Unit) {
    var asked by rememberSaveable { mutableStateOf(false) }
    Box(
        Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(28.dp))
            .background(if (granted) ZunoColors.Cream else ZunoColors.Soft)
            .then(
                if (granted) Modifier else Modifier.drawBehind {
                    drawRoundRect(
                        ZunoColors.Dashed, cornerRadius = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx()),
                        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f))),
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SpeechBubble(stringResource(if (granted) R.string.overlay_free_say else R.string.overlay_waiting_say), maxWidthDp = 240)
            PetImage(if (granted) R.drawable.zuno_normal else R.drawable.zuno_crying, 190, stringResource(R.string.alt_buddy))
        }
    }
    Text(stringResource(R.string.overlay_h1), style = display(30))
    Text(stringResource(R.string.overlay_body), style = body(15, 400, ZunoColors.Muted))
    if (asked && !granted) Text(stringResource(R.string.overlay_not_granted), style = body(14, 700, ZunoColors.Accent))
    Spacer(Modifier.height(8.dp))
    if (granted) PrimaryButton(stringResource(R.string.overlay_continue), onNext)
    else PrimaryButton(stringResource(R.string.overlay_cta), { asked = true; onAsk() })
}

@Composable
private fun ColumnScope.UsageStep(granted: Boolean, onConnect: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SpeechBubble(stringResource(R.string.usage_say), maxWidthDp = 270)
        PetImage(R.drawable.zuno_crying, 150, stringResource(R.string.alt_buddy))
    }
    Text(stringResource(R.string.usage_h1), style = display(30))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MoodTile(R.drawable.zuno_normal, R.string.usage_healthy, Modifier.weight(1f))
        MoodTile(R.drawable.zuno_zombie, R.string.usage_scrolling, Modifier.weight(1f))
        MoodTile(R.drawable.zuno_sleepy, R.string.usage_night, Modifier.weight(1f))
    }
    Card(bg = ZunoColors.Cream, radius = 14) { Text(stringResource(R.string.usage_privacy), style = body(14)) }
    Spacer(Modifier.height(8.dp))
    if (granted) {
        Text(stringResource(R.string.usage_connected), style = body(16, 700, ZunoColors.Health), modifier = Modifier.align(Alignment.CenterHorizontally))
        PrimaryButton(stringResource(R.string.overlay_continue), onNext)
    } else {
        PrimaryButton(stringResource(R.string.usage_cta), onConnect)
        TextButton(onClick = onNext, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.usage_later), style = body(16, 700, ZunoColors.Primary))
        }
    }
}

@Composable
private fun MoodTile(res: Int, label: Int, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(ZunoColors.White).padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(res), null, Modifier.size(64.dp))
        Text(stringResource(label), style = body(12, 700), textAlign = TextAlign.Center)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GoalStep(goalMin: Int, onPick: (Int) -> Unit, name: String, onNext: () -> Unit) {
    val presets = listOf(120, 180, 240)
    var custom by rememberSaveable { mutableStateOf(goalMin !in presets) }
    val say = when {
        custom -> R.string.goal_say_custom
        goalMin == 120 -> R.string.goal_say_2h
        goalMin == 240 -> R.string.goal_say_4h
        else -> R.string.goal_say_3h
    }
    Text(stringResource(R.string.goal_h1), style = display(30))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PetImage(if (!custom && goalMin == 240) R.drawable.zuno_zombie else R.drawable.zuno_normal, 160, stringResource(R.string.alt_buddy))
        Text(stringResource(say), style = body(16, 700), textAlign = TextAlign.Center, modifier = Modifier.heightIn(min = 24.dp))
    }
    val opts = listOf(
        Triple(false to 120, R.string.goal_2h, R.string.goal_2h_sub),
        Triple(false to 180, R.string.goal_3h, R.string.goal_3h_sub),
        Triple(false to 240, R.string.goal_4h, R.string.goal_4h_sub),
        Triple(true to 0, R.string.goal_custom, R.string.goal_custom_sub),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in opts.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((key, label, sub) in row) {
                    val isCustom = key.first
                    val on = if (isCustom) custom else !custom && goalMin == key.second
                    GoalOption(on, label, sub, Modifier.weight(1f)) {
                        if (isCustom) custom = true else { custom = false; onPick(key.second) }
                    }
                }
            }
        }
    }
    if (custom) {
        val lessDesc = stringResource(R.string.goal_minus)
        val moreDesc = stringResource(R.string.goal_plus)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            OutlineButton("−", { onPick((goalMin - 15).coerceAtLeast(30)) }, Modifier.semantics { contentDescription = lessDesc }.size(56.dp))
            Text(
                stringResource(R.string.goal_value, goalMin / 60, goalMin % 60), style = display(26),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            OutlineButton("+", { onPick((goalMin + 15).coerceAtMost(720)) }, Modifier.semantics { contentDescription = moreDesc }.size(56.dp))
        }
    }
    Text(stringResource(R.string.goal_change_later), style = body(14, 400, ZunoColors.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    PrimaryButton(stringResource(R.string.goal_cta), onNext)
}

@Composable
private fun GoalOption(on: Boolean, label: Int, sub: Int, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.heightIn(min = 84.dp).clip(shape)
            .background(if (on) ZunoColors.Primary else ZunoColors.White)
            .border(2.dp, if (on) ZunoColors.Primary else ZunoColors.Outline, shape)
            .semantics { selected = on }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
    ) {
        val ink = if (on) ZunoColors.White else ZunoColors.Ink
        Text(stringResource(label), style = display(26), color = ink)
        Text(stringResource(sub), style = body(13, 600, ink), modifier = Modifier.padding(top = 2.dp))
    }
}
