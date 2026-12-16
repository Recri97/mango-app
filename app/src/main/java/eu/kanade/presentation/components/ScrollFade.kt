package eu.kanade.presentation.components

import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity

// Mango -->
/**
 * How far the soft tail under a top bar scrim is visible, 0..1.
 * At the start position (nothing scrolled under the bar) it is 0, so the first items are not covered
 * by a gradient; it reaches 1 after the content scrolled [StatusBarScrim.TAIL] under the bar.
 */
@Composable
fun rememberScrollFadeDistance(): Float {
    val density = LocalDensity.current
    return with(density) { StatusBarScrim.TAIL.toPx() }
}

/** Tail progress from a [TopAppBarScrollBehavior]. Without a behavior there is no scroll info: tail stays on. */
@Composable
fun rememberScrollFade(scrollBehavior: TopAppBarScrollBehavior?): () -> Float {
    val distance = rememberScrollFadeDistance()
    return remember(scrollBehavior, distance) {
        {
            if (scrollBehavior == null) {
                1f
            } else {
                (-scrollBehavior.state.contentOffset / distance).coerceIn(0f, 1f)
            }
        }
    }
}

/**
 * Counts how far the content below it scrolled, for screens where no scroll state is at hand
 * (tab pages). Put [connection] on a parent of the scrolling content with Modifier.nestedScroll.
 * Only what the child scrollable itself consumed is counted, so pull-to-refresh does not disturb it.
 */
@Stable
class ScrollFadeTracker {
    /** Pixels the content moved up since the start position. */
    var scrolled by mutableFloatStateOf(0f)
        private set

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (consumed.y != 0f) scrolled = (scrolled - consumed.y).coerceAtLeast(0f)
            return Offset.Zero
        }
    }

    fun progress(distancePx: Float): Float = (scrolled / distancePx).coerceIn(0f, 1f)
}
// Mango <--
