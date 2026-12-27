package eu.kanade.tachiyomi.ui.recents

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.FloatingTabBar
import eu.kanade.presentation.components.FloatingTabItem
import eu.kanade.presentation.components.LocalRecents
import eu.kanade.presentation.components.LocalRecentsPage
import eu.kanade.presentation.components.LocalRecentsTitle
import eu.kanade.presentation.components.LocalRecentsToolbarModifier
import eu.kanade.presentation.components.LocalToolbarGradient
import eu.kanade.presentation.components.RecentsHost
import eu.kanade.presentation.components.RecentsPage
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.download.DownloadQueueScreen
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// Mango -->
/**
 * One nav tab for Updates and History: the same two screens, with a switch in the top bar.
 * Replaces the two separate tabs while "Merge Updates and History" is on (Settings > Appearance).
 */
data object RecentsTab : Tab {
    @Suppress("unused")
    private fun readResolve(): Any = RecentsTab

    const val MODE_UPDATES = "updates"
    const val MODE_HISTORY = "history"
    const val MODE_ADDED = "added"

    // Order of the pages and chips
    private val modes = listOf(MODE_ADDED, MODE_UPDATES, MODE_HISTORY)

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            return TabOptions(
                index = 1u,
                title = stringResource(KMR.strings.label_recents),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(DownloadQueueScreen)
    }

    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember { Injekt.get<UiPreferences>().showNavRecents.asState(scope) }.value
    }

    @Composable
    override fun Content() {
        val modePref = remember { Injekt.get<UiPreferences>().recentsMode }
        val mode by modePref.collectAsState()
        val modeIndex = modes.indexOf(mode).coerceAtLeast(0)

        // Neighbouring pages stay loaded side by side, like the Library categories, so swiping is smooth
        val pagerState = rememberPagerState(initialPage = modeIndex) { modes.size }
        val scope = rememberCoroutineScope()
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect {
                modePref.set(modes[it])
            }
        }
        LaunchedEffect(modeIndex) {
            if (pagerState.targetPage != modeIndex && !pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(modeIndex)
            }
        }

        // Mango: build only the visible page when Recents opens; the other page is prepared a moment later,
        // so opening the tab for the first time does not compose History and Updates in the same frame
        var preloadOther by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(700)
            preloadOther = true
        }

        val selectingPages = remember { mutableStateMapOf<Int, Boolean>() } // Mango
        var toolbarHeight by remember { mutableStateOf(0.dp) }
        var tabsHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        val host = remember(tabsHeight) {
            RecentsHost(tabsHeight = tabsHeight, onToolbarHeight = { toolbarHeight = it })
        }

        CompositionLocalProvider(
            LocalRecents provides host,
            LocalRecentsTitle provides { AppBarTitle(stringResource(KMR.strings.label_recents)) },
            // The floating tabs bring their own gradient together with the toolbar's
            LocalToolbarGradient provides false,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = if (preloadOther) 1 else 0,
                    key = { it },
                ) { page ->
                    // Mango: all pages have a toolbar. Each toolbar is moved back by the swipe distance and
                    // clipped to its page, so together they look like one toolbar that stays put
                    val stillToolbar = remember(page) {
                        Modifier.graphicsLayer {
                            translationX =
                                (pagerState.currentPage + pagerState.currentPageOffsetFraction - page) * size.width
                        }
                    }
                    val recentsPage = remember(page) {
                        RecentsPage(page, { pagerState.currentPage }, selectingPages)
                    }
                    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                        CompositionLocalProvider(
                            LocalRecentsToolbarModifier provides stillToolbar,
                            LocalRecentsPage provides recentsPage,
                        ) {
                            when (modes[page]) {
                                MODE_HISTORY -> HistoryTab.Content()
                                MODE_ADDED -> NewlyAddedPage()
                                else -> UpdatesTab.Content()
                            }
                        }
                    }
                }
                // One bar for all pages: the pill follows the pager
                FloatingTabBar(
                    items = listOf(
                        FloatingTabItem(title = stringResource(KMR.strings.label_newly_added)),
                        FloatingTabItem(title = stringResource(MR.strings.label_recent_updates)),
                        FloatingTabItem(title = stringResource(MR.strings.history)),
                    ),
                    selectedIndex = pagerState.targetPage,
                    onTabClick = { scope.launch { pagerState.animateScrollToPage(it) } },
                    fixedWidth = true, // Mango: chips share the full width
                    selectionPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction }, // Mango: pill follows the swipe
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = toolbarHeight)
                        .onSizeChanged { tabsHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}
// Mango <--
