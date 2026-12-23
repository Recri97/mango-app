package eu.kanade.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Port of DropSauce's StatusBarScrim: a plain colour fade that holds strong across the status bar
 * and then fades out smoothly (monotone cubic Hermite over the bar, cubic tail below it).
 */
object StatusBarScrim {

    /** Mango: only a thin soft edge below the bar, so the gradient ends right under the title bar or chips. */
    val TAIL = 8.dp

    /**
     * Mango: stops from LibraryM3E.kt. [barHeight] is the part that is covered strongly (status bar,
     * title and chips), [total] is the bar plus the soft tail below it.
     */
    fun brush(color: Color, barHeight: Float, total: Float): Brush {
        val bar = if (total <= 0f) 1f else (barHeight / total).coerceIn(0f, 1f)
        return Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to color,
                (bar * 0.80f) to color.copy(alpha = color.alpha * 0.96f),
                bar to color.copy(alpha = color.alpha * 0.80f),
                1.00f to Color.Transparent,
            ),
            startY = 0f,
            endY = total,
        )
    }
}

fun Modifier.statusBarScrim(color: Color, soft: Boolean = false): Modifier = drawBehind {
    // Mango: soft = plain fade from the colour at the top to transparent at the bottom
    val brush = if (soft) {
        Brush.verticalGradient(listOf(color, Color.Transparent), startY = 0f, endY = size.height)
    } else {
        StatusBarScrim.brush(color, size.height, size.height)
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
): Modifier = if (solidHeight == null) {
    drawBehind {
        val total = size.height + StatusBarScrim.TAIL.toPx()
        drawRect(
            brush = StatusBarScrim.brush(color, size.height, total),
            size = Size(size.width, total),
        )
    }
} else {
    // Mango: the same gradient as every other top bar (Settings): see topBarGradient. [solidHeight] only says that the
    // element has a toolbar and chips, the gradient runs over the whole height and then fades out in a short tail.
    topBarGradient(color, tailProgress = tailProgress)
}
