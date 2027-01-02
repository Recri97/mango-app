package mango.look

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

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
    return drawBehind {
        val progress = scrollBehavior
            ?.let { (-it.state.contentOffset / TailScroll.toPx()).coerceIn(0f, 1f) }
            ?: 0f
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
