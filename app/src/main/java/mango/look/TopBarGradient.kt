package mango.look

import kotlin.math.sqrt
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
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
fun Modifier.mangoTopBarGradient(
    scrollBehavior: TopAppBarScrollBehavior?,
    // False above swipeable pages, which draw the classic corners themselves so that they move with the swipe
    corners: Boolean = true,
): Modifier {
    val color = MaterialTheme.colorScheme.background
    val classic = LocalClassicDesign.current
    val classicColor = MaterialTheme.colorScheme.surface
    return drawBehind {
        val progress = scrollProgress(scrollBehavior)
        if (classic) {
            drawRect(classicColor)
            if (corners) drawClassicCorners(classicColor, size.height, progress)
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

/** 0..1: how far content went under the bar. */
private fun Density.scrollProgress(scrollBehavior: TopAppBarScrollBehavior?): Float = scrollBehavior
    ?.let { (-it.state.contentOffset / TailScroll.toPx()).coerceIn(0f, 1f) }
    ?: 0f

/**
 * Classic design only: the rounded top of content scrolled under a flat bar, drawn by the content itself. Use it on a
 * swipeable page, [top] being where the bar ends, or on an empty box right under the bar.
 */
@Composable
fun Modifier.mangoClassicCorners(scrollBehavior: TopAppBarScrollBehavior?, top: Dp = 0.dp): Modifier {
    if (!LocalClassicDesign.current) return this
    val color = MaterialTheme.colorScheme.surface
    return drawWithContent {
        drawContent()
        drawClassicCorners(color, top.toPx(), scrollProgress(scrollBehavior))
    }
}

/** Corner radius and side inset, the inset being the side margin of the cards. */
private val ClassicCorner = 16.dp
private val ClassicInset = 12.dp

/** Two inverted corners starting at [y]; [progress] 0..1 grows them in. */
private fun DrawScope.drawClassicCorners(color: Color, y: Float, progress: Float) {
    val radius = ClassicCorner.toPx() * progress
    if (radius <= 0.5f) return
    val inset = ClassicInset.toPx()
    val end = size.width - inset
    // Both shapes also fill the margin outside the corner, so nothing pokes out at the screen edges
    val left = Path().apply {
        moveTo(0f, y)
        lineTo(inset + radius, y)
        arcTo(Rect(inset, y, inset + 2 * radius, y + 2 * radius), 270f, -90f, false)
        lineTo(0f, y + radius)
        close()
    }
    val right = Path().apply {
        moveTo(size.width, y)
        lineTo(size.width, y + radius)
        lineTo(end, y + radius)
        arcTo(Rect(end - 2 * radius, y, end, y + 2 * radius), 0f, -90f, false)
        close()
    }
    drawPath(left, color)
    drawPath(right, color)
}
