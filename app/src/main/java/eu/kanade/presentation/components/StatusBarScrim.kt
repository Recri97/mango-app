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

fun Modifier.statusBarScrim(color: Color): Modifier = drawBehind {
    drawRect(brush = StatusBarScrim.brush(color, size.height, size.height))
}

/**
 * Scrim for a whole top bar. Draws behind the content.
 *
 * Without [solidHeight]: the old gradient (strong over this element, then a 56dp soft tail).
 *
 * With [solidHeight] (Mango, from LibraryM3E.kt):
 * - the first [solidHeight] (status bar + toolbar) is fully opaque, so covers never show through
 *   the title and the buttons;
 * - the rest of the element (the chips) is see-through only gradually (100% -> 84%, no visible edge where the solid part ends);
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
        // Mango: the status bar + toolbar part is no longer 100% opaque: the covers scrolling under it stay faintly
        // visible, while 90% -> 82% is still enough to keep the title and the buttons easy to read
        val topAlpha = base * TITLE_BAR_TOP_ALPHA
        val solidEndAlpha = base * TITLE_BAR_END_ALPHA
        drawRect(
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = topAlpha), color.copy(alpha = solidEndAlpha)),
                startY = 0f,
                endY = solid,
            ),
            size = Size(w, solid),
        )
        if (solid < h) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        color.copy(alpha = solidEndAlpha),
                        color.copy(alpha = solidEndAlpha * 0.84f),
                    ),
                    startY = solid,
                    endY = h,
                ),
                topLeft = Offset(0f, solid),
                size = Size(w, h - solid),
            )
        }
        val progress = tailProgress().coerceIn(0f, 1f)
        if (progress > 0f) {
            val tail = StatusBarScrim.TAIL.toPx()
            val start = if (solid < h) 0.84f else 1f
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(color.copy(alpha = solidEndAlpha * start * progress), Color.Transparent),
                    startY = h,
                    endY = h + tail,
                ),
                topLeft = Offset(0f, h),
                size = Size(w, tail),
            )
        }
    }
}

// Mango: opacity of the title bar scrim (status bar + toolbar), top and bottom of that part
private const val TITLE_BAR_TOP_ALPHA = 0.90f
private const val TITLE_BAR_END_ALPHA = 0.82f
