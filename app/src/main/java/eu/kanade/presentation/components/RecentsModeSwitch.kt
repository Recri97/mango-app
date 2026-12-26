package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp

// Mango -->
/**
 * State of the merged Recents tab. The Updates and History pages leave room for the floating
 * "Updates | History" pills that RecentsTab draws once, outside the pager, so the pill glides
 * while the pages are swiped.
 */
@Immutable
class RecentsHost(
    // Height of the pills row (measured by RecentsTab)
    val tabsHeight: Dp,
    // The page reports the height of its toolbar so the pills can sit right under it
    val onToolbarHeight: (Dp) -> Unit,
)

val LocalRecents = compositionLocalOf<RecentsHost?> { null }

/** Mango: keeps the Updates/History toolbar still while the Recents pager is swiped. */
val LocalRecentsToolbarModifier = compositionLocalOf<Modifier> { Modifier }

/** Title shown by the Updates/History app bars while they live inside the Recents tab. */
val LocalRecentsTitle = compositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * Wraps the body of the Updates/History screens. Outside the Recents tab it does nothing; inside it
 * draws the soft gradient behind the toolbar + pills and pushes the list down by the pills' height.
 */
@Composable
fun RecentsFloatingTabs(
    contentPadding: PaddingValues,
    content: @Composable (PaddingValues) -> Unit,
) {
    val host = LocalRecents.current
    if (host == null) {
        content(contentPadding)
        return
    }
    val direction = LocalLayoutDirection.current
    val toolbarHeight = contentPadding.calculateTopPadding()
    SideEffect { host.onToolbarHeight(toolbarHeight) }
    // Mango: the scrim tail only shows after this page scrolled
    val scrollFade = remember { ScrollFadeTracker() }
    val fadeDistance = rememberScrollFadeDistance()

    Box(modifier = Modifier.fillMaxSize().nestedScroll(scrollFade.connection)) {
        content(
            PaddingValues(
                start = contentPadding.calculateStartPadding(direction),
                top = toolbarHeight + host.tabsHeight,
                end = contentPadding.calculateEndPadding(direction),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
        TopBarsScrim(
            height = toolbarHeight + host.tabsHeight,
            modifier = Modifier.align(Alignment.TopCenter),
            solidHeight = toolbarHeight, // Mango
            tailProgress = { scrollFade.progress(fadeDistance) }, // Mango
        )
    }
}
// Mango <--
