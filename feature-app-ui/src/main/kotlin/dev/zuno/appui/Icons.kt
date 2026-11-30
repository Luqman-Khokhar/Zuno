package dev.zuno.appui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Stroke icons ported from the design SVGs (24x24, tinted by the caller). */
private fun icon(name: String, width: Float = 2f, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        for (d in paths) {
            addPath(
                PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black), strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

private fun circle(cx: Int, cy: Int, r: Int) = "M${cx - r},${cy} a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0"

object ZunoIcons {
    val Home = icon("home", 2f, "M3 11l9-8 9 8", "M5 10v10h14V10")
    val HomeActive = icon("homeActive", 2.2f, "M3 11l9-8 9 8", "M5 10v10h14V10")
    val Closet = icon("closet", 2f, "M8 3l4 3 4-3 5 4-3 3v10H6V10L3 7z")
    val ClosetActive = icon("closetActive", 2.2f, "M8 3l4 3 4-3 5 4-3 3v10H6V10L3 7z")
    val Share = icon("share", 2f, circle(18, 5, 3), circle(6, 12, 3), circle(18, 19, 3), "M8.6 13.5l6.8 4M15.4 6.5l-6.8 4")
    val ShareActive = icon("shareActive", 2.2f, circle(18, 5, 3), circle(6, 12, 3), circle(18, 19, 3), "M8.6 13.5l6.8 4M15.4 6.5l-6.8 4")
    val Gear = icon(
        "gear", 2f, circle(12, 12, 3),
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
    )
    val Flame = icon("flame", 2f, "M12 2c1 4 5 6 5 11a5 5 0 0 1-10 0c0-3 2-4 2-7 2 1 3 3 3 5")
    val Back = icon("back", 2.2f, "M15 5l-7 7 7 7")
}
