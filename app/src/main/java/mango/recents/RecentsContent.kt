package mango.recents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.launch
import mango.look.FloatingTabBar
import mango.look.FloatingTabItem
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

const val RECENTS_ADDED = 0
const val RECENTS_UPDATES = 1
const val RECENTS_HISTORY = 2

/** Newly added, Updates and History as pages of one tab. */
@Composable
fun RecentsContent() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val pagePreference = remember { context.appGraph.uiPreferences.mangoRecentsPage }
    val savedPage by pagePreference.collectAsState()
    val pagerState = rememberPagerState(initialPage = savedPage.coerceIn(RECENTS_ADDED, RECENTS_HISTORY)) { 3 }
    val scope = rememberCoroutineScope()
    val selecting = remember { mutableStateMapOf<Int, Boolean>() }
    val isSelecting = selecting[pagerState.currentPage] == true
    val titles = listOf(
        stringResource(MR.strings.label_newly_added),
        stringResource(MR.strings.label_recent_updates),
        stringResource(MR.strings.history),
    )

    LaunchedEffect(pagerState.settledPage) { pagePreference.set(pagerState.settledPage) }
    // Opened from a notification or shortcut while already here
    LaunchedEffect(savedPage) {
        if (savedPage != pagerState.targetPage && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(savedPage)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !isSelecting,
    ) { page ->
        val header = remember(page) {
            RecentsHeader(
                modifier = Modifier.graphicsLayer {
                    translationX = (pagerState.currentPage + pagerState.currentPageOffsetFraction - page) * size.width
                },
                chips = {
                    FloatingTabBar(
                        items = titles.map { FloatingTabItem(it) },
                        selectedIndex = pagerState.targetPage,
                        onTabClick = {
                            if (selecting[pagerState.currentPage] != true) {
                                scope.launch { pagerState.animateScrollToPage(it) }
                            }
                        },
                        fixedWidth = true,
                        selectionPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    )
                },
                onSelecting = { selecting[page] = it },
            )
        }
        DisposableEffect(page) {
            onDispose { selecting.remove(page) }
        }
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            CompositionLocalProvider(LocalRecentsHeader provides header) {
                when (page) {
                    RECENTS_ADDED -> NewlyAddedPage()
                    RECENTS_UPDATES -> UpdatesTab()
                    else -> HistoryTab()
                }
            }
        }
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Recents.reselectEventKey) {
        navigator.push(DownloadQueueRoute)
    }
}
