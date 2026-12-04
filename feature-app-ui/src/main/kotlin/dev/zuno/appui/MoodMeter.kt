package dev.zuno.appui

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.zuno.brain.Forecast
import dev.zuno.brain.HappyWhen
import dev.zuno.brain.Mood
import dev.zuno.overlay.moodWordRes
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Speedometer of how worn out he is, with what makes it better and what makes it worse. */
@Composable
fun MoodMeterCard(mood: Mood, f: Forecast, restMin: Int, wakeHour: Int, rows: List<ScrollRow>) {
    val ctx = LocalContext.current
    val wake = DateFormat.getTimeFormat(ctx).format(
        Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, wakeHour); set(Calendar.MINUTE, 0) }.time,
    )
    val word = stringResource(moodWordRes(mood))
    Card {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.meter_title), style = body(15, 700), modifier = Modifier.fillMaxWidth())
            Gauge(f.needle, stringResource(R.string.meter_alt, word))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Zone(R.string.meter_happy, ZunoColors.Health)
                Zone(R.string.meter_tired, ZunoColors.Energy)
                Zone(R.string.meter_zombie, ZunoColors.Alert)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when (f.happy) {
                        HappyWhen.Now -> stringResource(R.string.meter_now)
                        HappyWhen.PlugIn -> stringResource(R.string.meter_plug)
                        HappyWhen.Rest -> stringResource(if (mood == Mood.LowBattery) R.string.meter_rest_plug else R.string.meter_rest, restMin)
                        HappyWhen.Morning -> stringResource(R.string.meter_morning, wake)
                        HappyWhen.TomorrowMorning -> stringResource(R.string.meter_tomorrow, wake)
                    },
                    style = body(15, 700, ZunoColors.Primary),
                )
                if (mood == Mood.LowBattery && f.happy != HappyWhen.PlugIn && f.happy != HappyWhen.Rest) Note(stringResource(R.string.meter_plug))
                // A break that leads straight to happy is already the line above.
                f.afterRest?.takeIf { f.happy != HappyWhen.Rest }?.let {
                    Note(stringResource(R.string.meter_after_rest, restMin, stringResource(moodWordRes(it))))
                }
                if (rows.any { it.limit in 1..it.count }) Note(stringResource(R.string.meter_limit_hint))

                val worse = f.worse
                if (worse != null && (f.worseInMin != null || f.worseInScroll != null)) {
                    Text(stringResource(R.string.meter_worse, stringResource(moodWordRes(worse))), style = body(14, 700))
                    f.worseInMin?.let { Note(stringResource(R.string.meter_worse_min, duration(it))) }
                    f.worseInScroll?.let { left ->
                        rows.firstOrNull { it.pkg == left.pkg }?.let { r ->
                            val unit = stringResource(if (r.reels) R.string.scroll_unit_reels else R.string.scroll_unit_swipes)
                            Note(stringResource(if (f.worseInMin != null) R.string.meter_worse_scroll_or else R.string.meter_worse_scroll, left.more, unit, r.label))
                        }
                    }
                }
                f.sadInMin?.let { Note(stringResource(R.string.meter_sad, duration(it))) }
                if (mood == Mood.Zombie) Note(stringResource(R.string.meter_worst))
            }
        }
    }
}

private fun duration(min: Int) = if (min >= 60) "${min / 60}h ${min % 60}m" else "${min}m"

@Composable
private fun Note(text: String) = Text(text, style = body(13, 400, ZunoColors.Muted))

/** Colour key, always with its word. */
@Composable
private fun Zone(label: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(stringResource(label), style = body(12, 700))
    }
}

@Composable
private fun Gauge(value: Float, description: String) {
    val shown by animateFloatAsState(value, label = "needle")
    Canvas(Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1.8f).semantics { contentDescription = description }) {
        val thick = 18.dp.toPx()
        val radius = minOf(size.width / 2f, size.height - 10.dp.toPx()) - thick / 2f
        val centre = Offset(size.width / 2f, size.height - 10.dp.toPx())
        val box = Offset(centre.x - radius, centre.y - radius)
        listOf(ZunoColors.Health, ZunoColors.Energy, ZunoColors.Alert).forEachIndexed { i, color ->
            // A small gap between zones, so they differ by shape as well as colour.
            drawArc(color, 180f + i * 60f + 1f, 58f, false, box, Size(radius * 2f, radius * 2f), style = Stroke(thick))
        }
        val angle = PI * (1.0 + shown)
        val tip = Offset(centre.x + (cos(angle) * (radius - thick)).toFloat(), centre.y + (sin(angle) * (radius - thick)).toFloat())
        drawLine(ZunoColors.Ink, centre, tip, 5.dp.toPx(), StrokeCap.Round)
        drawCircle(ZunoColors.Ink, 9.dp.toPx(), centre)
    }
}
