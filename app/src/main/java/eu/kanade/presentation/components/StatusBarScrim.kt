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

    /** Mango: fixed scrim height from gradient_scrim.kt (HeaderScrim). */
    val HEIGHT = 150.dp

    // Mango: stops copied from gradient_scrim.kt: solid, 96% at 55%, 60% at 78%, transparent at the bottom
    fun brush(color: Color): Brush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to color,
            0.55f to color.copy(alpha = color.alpha * 0.96f),
            0.78f to color.copy(alpha = color.alpha * 0.60f),
            1.00f to Color.Transparent,
        ),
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
        size = Size(size.width, maxOf(size.height, StatusBarScrim.HEIGHT.toPx())),
    )
}
