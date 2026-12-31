package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.core.preference.PreferenceMutableState
import eu.kanade.presentation.components.LocalOldUi
import eu.kanade.presentation.components.TopBarsScrim
import eu.kanade.presentation.util.isTabletUi
import eu.kanade.tachiyomi.ui.library.LibraryItem
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.presentation.core.components.material.PullRefresh

@Composable
fun LibraryContent(
    categories: List<Category>,
    // KMK -->
    activeCategoryIndex: Int,
    // KMK <--
    searchQuery: String?,
    selection: Set<Long>,
    contentPadding: PaddingValues,
    currentPage: Int,
    hasActiveFilters: Boolean,
    showPageTabs: Boolean,
    onChangeCurrentPage: (Int) -> Unit,
    onClickManga: (Long) -> Unit,
    onContinueReadingClicked: ((LibraryManga) -> Unit)?,
    onToggleSelection: (Category, LibraryManga) -> Unit,
    onToggleRangeSelection: (Category, LibraryManga) -> Unit,
    onRefresh: () -> Boolean,
    onGlobalSearchClicked: () -> Unit,
    getItemCountForCategory: (Category) -> Int?,
    getDisplayMode: (Int) -> PreferenceMutableState<LibraryDisplayMode>,
    getColumnsForOrientation: (Boolean) -> PreferenceMutableState<Int>,
    getItemsForCategory: (Category) -> List<LibraryItem>,
) {
    // The grid scrolls under the toolbar and the tab row; one gradient (TopBarsScrim) covers both.
    val density = LocalDensity.current
    var tabsHeightPx by remember { mutableIntStateOf(0) }
    val showTabs = showPageTabs && categories.isNotEmpty() && (categories.size > 1 || !categories.first().isSystemCategory)
    val tabsHeight = if (showTabs) with(density) { tabsHeightPx.toDp() } else 0.dp
    val toolbarHeight = contentPadding.calculateTopPadding()
    // Mango: 0 at the start position, 1 once the grid scrolled a little (drives the scrim tail)
    val scrollFade = remember { mutableFloatStateOf(0f) }
    val oldUi = LocalOldUi.current // Mango

    Box(
        modifier = Modifier.padding(
            start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
            end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
        ),
    ) {
        val pagerState = rememberPagerState(currentPage) { categories.size }

        val scope = rememberCoroutineScope()
        // Room for the floating navigation bar that overlays the bottom of the screen.
        val floatingNavPadding = if (isTabletUi()) 0.dp else 8.dp
        var isRefreshing by remember(pagerState.settledPage) { mutableStateOf(false) } // Mango: settledPage, no recomposition mid-swipe

        if (showTabs) {
            LaunchedEffect(categories) {
                // KMK -->
                val targetPage = when {
                    categories.isEmpty() -> 0
                    activeCategoryIndex != pagerState.currentPage -> activeCategoryIndex.coerceAtMost(categories.size - 1)
                    pagerState.currentPage >= categories.size -> categories.size - 1
                    else -> pagerState.currentPage
                }
                if (targetPage != pagerState.currentPage) {
                    pagerState.scrollToPage(targetPage)
                }
                // KMK <--
            }
        }

        PullRefresh(
            refreshing = isRefreshing,
            enabled = selection.isEmpty(),
            // Keep the spinner below the toolbar and tab row
            indicatorPadding = PaddingValues(top = toolbarHeight + tabsHeight),
            onRefresh = {
                val started = onRefresh()
                if (!started) return@PullRefresh
                scope.launch {
                    // Fake refresh status but hide it after a second as it's a long running task
                    isRefreshing = true
                    delay(1.seconds)
                    isRefreshing = false
                }
            },
        ) {
            LibraryPager(
                state = pagerState,
                scrollFade = scrollFade, // Mango
                contentPadding = PaddingValues(
                    top = toolbarHeight + tabsHeight,
                    bottom = contentPadding.calculateBottomPadding() + floatingNavPadding,
                ),
                hasActiveFilters = hasActiveFilters,
                selection = selection,
                searchQuery = searchQuery,
                onGlobalSearchClicked = onGlobalSearchClicked,
                getCategoryForPage = { page -> categories[page] },
                getDisplayMode = getDisplayMode,
                getColumnsForOrientation = getColumnsForOrientation,
                getItemsForCategory = getItemsForCategory,
                onClickManga = { category, manga ->
                    if (selection.isNotEmpty()) {
                        onToggleSelection(category, manga)
                    } else {
                        onClickManga(manga.manga.id)
                    }
                },
                onLongClickManga = onToggleRangeSelection,
                onClickContinueReading = onContinueReadingClicked,
            )
        }

        // One gradient over the toolbar and the tab row, the content shows through below it.
        TopBarsScrim(
            height = toolbarHeight + tabsHeight,
            modifier = Modifier.align(Alignment.TopCenter),
            solidHeight = toolbarHeight, // Mango: covers show faintly through the title bar (see topBarScrim)
            // Mango: no gradient before scrolling. Old UI: flat bar, the pages round their own corners
            tailProgress = { if (oldUi) 0f else scrollFade.floatValue },
        )

        if (showTabs) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = toolbarHeight)
                    .onSizeChanged { tabsHeightPx = it.height },
            ) {
                LibraryTabs(
                    categories = categories,
                    pagerState = pagerState,
                    getItemCountForCategory = getItemCountForCategory,
                    onTabItemClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(it)
                        }
                    },
                )
            }
        }

        // Mango: report the page once the swipe settled; reporting at the half-way point made the whole screen
        // recompose in the middle of the gesture
        LaunchedEffect(pagerState.settledPage) {
            onChangeCurrentPage(pagerState.settledPage)
        }
    }
}
