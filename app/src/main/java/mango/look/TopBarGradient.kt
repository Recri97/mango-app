package mango.look

import kotlin.math.sqrt
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/** False when a screen draws one gradient over its title bar and chips together. */
val LocalToolbarGradient = compositionLocalOf { true }

/** Soft fade of the reader and details title bars: dark behind the title, no visible edge at the bottom. */
fun Modifier.mangoSoftTopScrim(color: Color, alpha: () -> Float = { 1f }): Modifier = drawBehind {
    val strength = alpha()
    if (strength <= 0.001f) return@drawBehind
    val total = size.height + Tail.toPx()
    val stops = Array(SOFT_STEPS + 1) { i ->
        val y = i / SOFT_STEPS.toFloat()
        val t = ((y - SOFT_HOLD) / (1f - SOFT_HOLD)).coerceIn(0f, 1f)
        val p = t * sqrt(t)
        y to color.copy(alpha = strength * TOP_ALPHA * (1f - p * p * (3f - 2f * p)))
    }
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = total),
        size = Size(size.width, total),
    )
}

private const val SOFT_STEPS = 20
private const val SOFT_HOLD = 0.3f

/** How far the fade reaches below the bar once content scrolled under it. */
private val Tail = 20.dp

/** How far above the bottom of the bar the fade already starts. */
private val FadeInside = 12.dp

/** Scroll distance over which the tail fades in. */
private val TailScroll = 56.dp

private const val FADE_STEPS = 10
private const val TOP_ALPHA = 0.92f
private const val HOLD_ALPHA = 0.88f

/**
 * The title bar of Mango: the page colour, strong over the status bar and title, then an eased fade. Without a
 * [scrollBehavior] there is no tail, so nothing dims tabs or chips right under the bar.
 */
@Composable
fun Modifier.mangoTopBarGradient(scrollBehavior: TopAppBarScrollBehavior?): Modifier {
    val color = MaterialTheme.colorScheme.background
    val classic = LocalClassicDesign.current
    val classicColor = MaterialTheme.colorScheme.surface
    return drawBehind {
        val progress = scrollBehavior
            ?.let { (-it.state.contentOffset / TailScroll.toPx()).coerceIn(0f, 1f) }
            ?: 0f
        if (classic) {
            drawClassicBar(classicColor, progress)
            return@drawBehind
        }
        val total = size.height + Tail.toPx() * progress
        if (total <= 0f) return@drawBehind
        val start = ((size.height - FadeInside.toPx()) / total).coerceIn(0f, 1f)
        val stops = Array(FADE_STEPS + 2) { i ->
            if (i == 0) {
                0f to color.copy(alpha = TOP_ALPHA)
            } else {
                val t = (i - 1) / FADE_STEPS.toFloat()
                val eased = t * t * (3f - 2f * t)
                (start + (1f - start) * t) to color.copy(alpha = HOLD_ALPHA * (1f - eased))
            }
        }
        drawRect(
            brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = total),
            size = Size(size.width, total),
        )
    }
}

/** Corner radius and side inset of the rounded top which content gets below a classic bar. */
private val ClassicCorner = 16.dp
private val ClassicInset = 12.dp

/**
 * A flat bar. While content is scrolled under it, two inverted corners below its ends cut that content with a rounded
 * top; [progress] 0..1 grows them in.
 */
private fun DrawScope.drawClassicBar(color: Color, progress: Float) {
    drawRect(color)
    val radius = ClassicCorner.toPx() * progress
    if (radius <= 0.5f) return
    val inset = ClassicInset.toPx()
    val bottom = size.height
    val end = size.width - inset
    // Both shapes also fill the margin outside the corner, so nothing pokes out at the screen edges
    val left = Path().apply {
        moveTo(0f, bottom)
        lineTo(inset + radius, bottom)
        arcTo(Rect(inset, bottom, inset + 2 * radius, bottom + 2 * radius), 270f, -90f, false)
        lineTo(0f, bottom + radius)
        close()
    }
    val right = Path().apply {
        moveTo(size.width, bottom)
        lineTo(size.width, bottom + radius)
        lineTo(end, bottom + radius)
        arcTo(Rect(end - 2 * radius, bottom, end, bottom + 2 * radius), 0f, -90f, false)
        close()
    }
    drawPath(left, color)
    drawPath(right, color)
}
