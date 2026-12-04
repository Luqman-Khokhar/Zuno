package dev.zuno.appui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ZunoColors {
    val Bg = Color(0xFFF6F1FF)
    val Ink = Color(0xFF2A1B47)
    val Primary = Color(0xFF3B1F6E)
    val Accent = Color(0xFF6A3FD0)
    val Yellow = Color(0xFFFFD93D)
    val Cream = Color(0xFFFFF6DF)
    val Soft = Color(0xFFEEE5FF)
    val Track = Color(0xFFE3D7FB)
    val Outline = Color(0xFFCDBAF5)
    val Dashed = Color(0xFFB79CF0)
    val Muted = Color(0xFF5A4B75)
    val Muted2 = Color(0xFF6B5C86)
    val White = Color(0xFFFFFFFF)
    val Energy = Color(0xFFE0A800)
    val Health = Color(0xFF2E9E62)
    val Streak = Color(0xFFB26A00)
    val Alert = Color(0xFFE5534B)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun baloo(w: Int) = Font(R.font.baloo2, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Baloo = FontFamily(baloo(500), baloo(700), baloo(800))
val Nunito = FontFamily(nunito(400), nunito(600), nunito(700), nunito(800))

private val scheme = lightColorScheme(
    primary = ZunoColors.Primary,
    onPrimary = ZunoColors.White,
    secondary = ZunoColors.Accent,
    background = ZunoColors.Bg,
    onBackground = ZunoColors.Ink,
    surface = ZunoColors.White,
    onSurface = ZunoColors.Ink,
    outline = ZunoColors.Outline,
)

private val typography = Typography(
    bodyLarge = TextStyle(fontFamily = Nunito, fontSize = 16.sp, lineHeight = 24.sp, color = ZunoColors.Ink),
    bodyMedium = TextStyle(fontFamily = Nunito, fontSize = 14.sp, lineHeight = 20.sp, color = ZunoColors.Ink),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 18.sp),
)

@Composable
fun ZunoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography) {
        Surface(color = ZunoColors.Bg, contentColor = ZunoColors.Ink, content = content)
    }
}

fun display(size: Int, weight: Int = 800) = TextStyle(
    fontFamily = Baloo, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = (size * 1.1f).sp, color = ZunoColors.Ink,
)

fun body(size: Int, weight: Int = 400, color: Color = ZunoColors.Ink) = TextStyle(
    fontFamily = Nunito, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = (size * 1.45f).sp, color = color,
)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ZunoColors.Primary, contentColor = ZunoColors.White,
            disabledContainerColor = ZunoColors.Track, disabledContentColor = ZunoColors.Muted2,
        ),
    ) { Text(text, style = body(18, 700, Color.Unspecified)) }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.dp, if (enabled) ZunoColors.Primary else ZunoColors.Outline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = ZunoColors.White, contentColor = ZunoColors.Primary),
    ) { Text(text, style = body(16, 700, Color.Unspecified)) }
}

@Composable
fun StepBar(step: Int, modifier: Modifier = Modifier) {
    val desc = androidx.compose.ui.res.stringResource(R.string.step_of, step)
    Row(modifier.fillMaxWidth().semantics { contentDescription = desc }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 1..4) {
            Box(
                Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (i <= step) ZunoColors.Accent else ZunoColors.Track),
            )
        }
    }
}

/** White bubble with ink border and a small tail, as in the design screens. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, maxWidthDp: Int = 260) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text,
            style = body(16, 700),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = maxWidthDp.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ZunoColors.White)
                .border(2.dp, ZunoColors.Ink, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp),
        )
        Box(
            Modifier.size(width = 20.dp, height = 12.dp).drawBehind {
                val p = Path().apply {
                    moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close()
                }
                drawPath(p, ZunoColors.Ink)
            },
        )
    }
}

@Composable
fun PetImage(res: Int, sizeDp: Int, alt: String?, bob: Boolean = true, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val still = remember {
        android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val t = rememberInfiniteTransition(label = "bob")
    val dy by t.animateFloat(
        0f, if (bob && !still) -8f else 0f,
        infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "dy",
    )
    Image(
        painter = painterResource(res),
        contentDescription = alt,
        modifier = modifier.size(sizeDp.dp).graphicsLayer { translationY = dy.dp.toPx() },
    )
}

@Composable
fun Card(modifier: Modifier = Modifier, bg: Color = ZunoColors.White, radius: Int = 20, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(radius.dp)).background(bg).padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
}
