package eu.kanade.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Port of DropSauce's StatusBarScrim: a plain colour fade that holds strong across the status bar
 * and then fades out smoothly (monotone cubic Hermite over the bar, cubic tail below it).
 */
object StatusBarScrim {

    /** Soft tail that runs below the bar (Mango: fixed, like the reference design, not a multiple). */
    val TAIL = 24.dp

    // Mango: 90% at the top to 0% at the bottom, eased (smoothstep) so neither end has a hard edge
    private const val MAX_ALPHA = 0.9f
    private const val HOLD = 0.6f
    private const val STOP_COUNT = 24

    fun brush(color: Color): Brush = Brush.verticalGradient(
        colorStops = Array(STOP_COUNT) { i ->
            val t = i / (STOP_COUNT - 1f)
            // strong over the bar, then eased out over the tail (smoothstep: no hard edge at either end)
            val f = ((t - HOLD) / (1f - HOLD)).coerceIn(0f, 1f)
            val eased = f * f * (3f - 2f * f)
            t to color.copy(alpha = color.alpha * MAX_ALPHA * (1f - eased))
        },
    )
}

fun Modifier.statusBarScrim(color: Color): Modifier = drawBehind {
    drawRect(brush = StatusBarScrim.brush(color))
}

/**
 * Same DropSauce fade, but for a whole top bar: the strong part covers this element (status bar and
 * toolbar), the soft tail runs a fixed distance below it. Draws behind the content.
 */
fun Modifier.topBarScrim(color: Color): Modifier = drawBehind {
    drawRect(
        brush = StatusBarScrim.brush(color),
        size = Size(size.width, size.height + StatusBarScrim.TAIL.toPx()),
    )
}
