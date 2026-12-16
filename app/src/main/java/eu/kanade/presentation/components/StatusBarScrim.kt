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

    /** Mango: soft tail below the bar, from LibraryM3E.kt (LibraryHeader fade = 56dp). */
    val TAIL = 56.dp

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

fun Modifier.statusBarScrim(color: Color): Modifier = drawBehind {
    drawRect(brush = StatusBarScrim.brush(color, size.height, size.height))
}

/**
 * Scrim for a whole top bar: strong over this element (status bar, toolbar, chips), then a 56dp
 * soft tail below it. Draws behind the content.
 */
fun Modifier.topBarScrim(color: Color): Modifier = drawBehind {
    val total = size.height + StatusBarScrim.TAIL.toPx()
    drawRect(
        brush = StatusBarScrim.brush(color, size.height, total),
        size = Size(size.width, total),
    )
}
