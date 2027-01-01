package eu.kanade.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/**
 * Port of DropSauce's StatusBarScrim: a plain colour fade that holds strong across the status bar
 * and then fades out smoothly (monotone cubic Hermite over the bar, cubic tail below it).
 */
object StatusBarScrim {

    /** Mango: how far the fade reaches below the bar, so it ends just under the title bar or chips. */
    val TAIL = 20.dp

    /** Mango: how far above the bottom of the bar the fade already starts. */
    val FADE_INSIDE = 12.dp

    private const val FADE_STEPS = 10
    // Mango: opacity at the very top (status bar) and where the fade starts
    private const val TOP_ALPHA = 0.92f
    private const val HOLD_ALPHA = 0.88f

    /**
     * Mango: strong over the bar, then an eased (smoothstep) fade without any visible edge. The fade starts
     * [fadeInside] pixels above [barHeight] and reaches full transparency at [total].
     */
    fun brush(color: Color, barHeight: Float, total: Float, fadeInside: Float): Brush {
        val start = if (total <= 0f) 0f else ((barHeight - fadeInside) / total).coerceIn(0f, 1f)
        val stops = Array(FADE_STEPS + 2) { i ->
            if (i == 0) {
                0f to color.copy(alpha = color.alpha * TOP_ALPHA)
            } else {
                val t = (i - 1) / FADE_STEPS.toFloat()
                val eased = t * t * (3f - 2f * t)
                (start + (1f - start) * t) to color.copy(alpha = color.alpha * HOLD_ALPHA * (1f - eased))
            }
        }
        return Brush.verticalGradient(colorStops = stops, startY = 0f, endY = total)
    }
}

fun Modifier.statusBarScrim(color: Color, soft: Boolean = false): Modifier = drawBehind {
    // Mango: soft = plain fade from the colour at the top to transparent at the bottom
    val brush = if (soft) {
        Brush.verticalGradient(listOf(color, Color.Transparent), startY = 0f, endY = size.height)
    } else {
        StatusBarScrim.brush(color, size.height, size.height, StatusBarScrim.FADE_INSIDE.toPx())
    }
    drawRect(brush = brush)
}

/**
 * Scrim for a whole top bar. Draws behind the content.
 *
 * Without [solidHeight]: the old gradient (strong over this element, then a short soft tail).
 *
 * With [solidHeight] (Mango): same look as the Settings top bar ([topBarGradient]: strong over the whole element, then a
 * short tail), the tail scaled by [tailProgress] (0..1) so at the start position, before scrolling, nothing covers the
 * first row of covers. [solidHeight] itself is no longer used for drawing.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.topBarScrim(
    color: Color,
    solidHeight: Dp? = null,
    tailProgress: () -> Float = { 1f },
    // Mango: plain fill (Komikku look); only used together with [solidHeight]
    solid: Boolean = false,
    // Mango: see [topBarGradient]
    solidInset: Dp = 12.dp,
): Modifier = if (solidHeight == null) {
    drawBehind {
        val total = size.height + StatusBarScrim.TAIL.toPx()
        drawRect(
            brush = StatusBarScrim.brush(color, size.height, total, StatusBarScrim.FADE_INSIDE.toPx()),
            size = Size(size.width, total),
        )
    }
} else {
    // Mango: the same gradient as every other top bar (Settings): see topBarGradient. [solidHeight] only says that the
    // element has a toolbar and chips, the gradient runs over the whole height and then fades out in a short tail.
    topBarGradient(color, tailProgress = tailProgress, solid = solid, solidInset = solidInset)
}

/**
 * Mango: the soft fade of the reader and details title bars. It reaches as far as the other top bars (the bar plus the
 * tail) but thins out over most of that height, so no edge shows on a bright page or cover.
 */
fun Modifier.softTopScrim(color: Color, alpha: () -> Float = { 1f }): Modifier = drawBehind {
    val strength = alpha()
    if (strength <= 0.001f) return@drawBehind
    val total = size.height + StatusBarScrim.TAIL.toPx()
    val stops = Array(SOFT_STEPS + 1) { i ->
        val y = i / SOFT_STEPS.toFloat()
        val t = ((y - SOFT_HOLD) / (1f - SOFT_HOLD)).coerceIn(0f, 1f)
        // Slow at the start to stay dark behind the title, flat again at the end
        val p = t * sqrt(t)
        y to color.copy(alpha = color.alpha * strength * SOFT_TOP_ALPHA * (1f - p * p * (3f - 2f * p)))
    }
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = total),
        size = Size(size.width, total),
    )
}

private const val SOFT_STEPS = 20
private const val SOFT_HOLD = 0.3f
private const val SOFT_TOP_ALPHA = 0.92f
