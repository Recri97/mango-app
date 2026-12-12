package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

// Mango -->
/**
 * State of the merged Recents tab. The Updates and History screens read it to show the floating
 * "Updates | History" pills (like the Library category tabs) and the "Recents" title.
 */
@Immutable
class RecentsHost(
    val showHistory: Boolean,
    val onSelect: (history: Boolean) -> Unit,
)

private var lastRecentsIndex: Int? = null

val LocalRecents = compositionLocalOf<RecentsHost?> { null }

/** Title shown by the Updates/History app bars while they live inside the Recents tab. */
val LocalRecentsTitle = compositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * Wraps the body of the Updates/History screens. Outside the Recents tab it does nothing; inside it
 * adds the floating Updates | History pills under the toolbar, with the same soft gradient the
 * Library uses, and pushes the list down by their height.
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
    val selected = if (host.showHistory) 1 else 0
    // The bar is rebuilt when Updates/History swap, so it starts from the previous slot and glides
    val density = LocalDensity.current
    SideEffect { lastRecentsIndex = selected }
    val direction = LocalLayoutDirection.current
    var tabsHeightPx by remember { mutableIntStateOf(0) }
    val tabsHeight = with(density) { tabsHeightPx.toDp() }
    val toolbarHeight = contentPadding.calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        content(
            PaddingValues(
                start = contentPadding.calculateStartPadding(direction),
                top = toolbarHeight + tabsHeight,
                end = contentPadding.calculateEndPadding(direction),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        )
        TopBarsScrim(height = toolbarHeight + tabsHeight, modifier = Modifier.align(Alignment.TopCenter))
        FloatingTabBar(
            items = listOf(
                FloatingTabItem(title = stringResource(MR.strings.label_recent_updates)),
                FloatingTabItem(title = stringResource(MR.strings.history)),
            ),
            selectedIndex = selected,
            onTabClick = { host.onSelect(it == 1) },
            animateFrom = lastRecentsIndex,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = toolbarHeight)
                .onSizeChanged { tabsHeightPx = it.height },
        )
    }
}
// Mango <--
