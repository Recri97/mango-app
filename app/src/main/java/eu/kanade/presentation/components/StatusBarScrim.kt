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
 * Without [solidHeight]: the old gradient (strong over this element, then a 56dp soft tail).
 *
 * With [solidHeight] (Mango, from LibraryM3E.kt):
 * - the element is one continuous gradient (97% at the top of the status bar, 80% at the bottom of the
 *   toolbar [solidHeight], 62% at the bottom of the chips), so covers show faintly but the title stays readable;
 * - the 56dp tail below it is scaled by [tailProgress] (0..1), so at the start position, before
 *   scrolling, nothing covers the first row of covers.
 */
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
    drawBehind {
        val h = size.height
        val w = size.width
        val solid = solidHeight.toPx().coerceIn(0f, h)
        val base = color.alpha
        // Mango: one continuous gradient over status bar + toolbar + chips (strong at the top, fading down),
        // so there is no solid band behind the status bar and no visible edge where the toolbar ends
        val topAlpha = base * TITLE_BAR_TOP_ALPHA
        val solidEndAlpha = base * TITLE_BAR_END_ALPHA
        val chipsEndAlpha = base * TITLE_BAR_CHIPS_END_ALPHA
        val stops = if (solid in 1f..(h - 1f)) {
            arrayOf(
                0f to color.copy(alpha = topAlpha),
                (solid / h) to color.copy(alpha = solidEndAlpha),
                1f to color.copy(alpha = chipsEndAlpha),
            )
        } else {
            arrayOf(
                0f to color.copy(alpha = topAlpha),
                1f to color.copy(alpha = if (solid >= h) solidEndAlpha else chipsEndAlpha),
            )
        }
        drawRect(
            brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = h),
            size = Size(w, h),
        )
        val progress = tailProgress().coerceIn(0f, 1f)
        if (progress > 0f) {
            val tail = StatusBarScrim.TAIL.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(stops.last().second.let { it.copy(alpha = it.alpha * progress) }, Color.Transparent),
                    startY = h,
                    endY = h + tail,
                ),
                topLeft = Offset(0f, h),
                size = Size(w, tail),
            )
        }
    }
}

// Mango: opacity of the title bar scrim: top of the status bar, bottom of the toolbar, bottom of the chips
private const val TITLE_BAR_TOP_ALPHA = 0.97f
private const val TITLE_BAR_END_ALPHA = 0.80f
private const val TITLE_BAR_CHIPS_END_ALPHA = 0.62f
