package eu.kanade.presentation.library.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import eu.kanade.core.preference.PreferenceMutableState
import eu.kanade.tachiyomi.ui.library.LibraryItem
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.util.plus

@OptIn(FlowPreview::class)
@Composable
fun LibraryPager(
    state: PagerState,
    // Mango: receives 0..1 scroll progress of the current page (see TopBarsScrim)
    scrollFade: MutableFloatState? = null,
    contentPadding: PaddingValues,
    hasActiveFilters: Boolean,
    selection: Set<Long>,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
    getCategoryForPage: (Int) -> Category,
    getDisplayMode: (Int) -> PreferenceMutableState<LibraryDisplayMode>,
    getColumnsForOrientation: (Boolean) -> PreferenceMutableState<Int>,
    getItemsForCategory: (Category) -> List<LibraryItem>,
    onClickManga: (Category, LibraryManga) -> Unit,
    onLongClickManga: (Category, LibraryManga) -> Unit,
    onClickContinueReading: ((LibraryManga) -> Unit)?,
) {
    // Mango: every category page keeps its own scroll state; when a swipe starts, the neighbouring
    // pages are moved to the scroll position of the current one, so swiping keeps the position.
    val gridStates = remember { HashMap<Int, LazyGridState>() }
    val listStates = remember { HashMap<Int, LazyListState>() }
    LaunchedEffect(state) {
        // Mango: done when scrolling is idle. Doing it at the start of a swipe made the neighbouring
        // grids measure and load covers during the swipe, and that was the lag.
        snapshotFlow {
            val current = state.currentPage
            val grid = gridStates[current]
            val list = listStates[current]
            listOf(
                state.isScrollInProgress,
                current,
                grid?.firstVisibleItemIndex,
                grid?.firstVisibleItemScrollOffset,
                list?.firstVisibleItemIndex,
                list?.firstVisibleItemScrollOffset,
            )
        }
            .debounce(250)
            .collect {
                if (state.isScrollInProgress) return@collect
                val current = state.currentPage
                listOf(current - 1, current + 1).forEach { target ->
                    gridStates[current]?.let { source ->
                        gridStates[target]?.requestScrollToItem(
                            source.firstVisibleItemIndex,
                            source.firstVisibleItemScrollOffset,
                        )
                    }
                    listStates[current]?.let { source ->
                        listStates[target]?.requestScrollToItem(
                            source.firstVisibleItemIndex,
                            source.firstVisibleItemScrollOffset,
                        )
                    }
                }
            }
    }
    HorizontalPager(
        modifier = Modifier.fillMaxSize(),
        state = state,
        // Mango: the neighbouring page is built while idle, not in the middle of the swipe (that was the lag)
        beyondViewportPageCount = 1,
        verticalAlignment = Alignment.Top,
    ) { page ->
        // Mango: around the SETTLED page, so nothing new is composed half-way through a swipe
        if (page !in ((state.settledPage - 1)..(state.settledPage + 1))) {
            // To make sure only one offscreen page is being composed
            return@HorizontalPager
        }
        val category = getCategoryForPage(page)
        val gridState = gridStates.getOrPut(page) { LazyGridState() }
        val listState = listStates.getOrPut(page) { LazyListState() }
        val items = getItemsForCategory(category)
        val displayMode by getDisplayMode(page)

        // Mango: report how far the current page is scrolled, over the height of the scrim tail
        if (scrollFade != null && page == state.currentPage) {
            val tailPx = with(LocalDensity.current) { 56.dp.toPx() }
            val isEmpty = items.isEmpty()
            LaunchedEffect(gridState, listState, displayMode, isEmpty, tailPx) {
                snapshotFlow {
                    when {
                        isEmpty -> 0f
                        displayMode == LibraryDisplayMode.List -> listState.scrollFadeProgress(tailPx)
                        else -> gridState.scrollFadeProgress(tailPx)
                    }
                }.collect { scrollFade.floatValue = it }
            }
        }

        if (items.isEmpty()) {
            LibraryPagerEmptyScreen(
                searchQuery = searchQuery,
                hasActiveFilters = hasActiveFilters,
                contentPadding = contentPadding,
                onGlobalSearchClicked = onGlobalSearchClicked,
            )
            return@HorizontalPager
        }

        val columns by if (displayMode != LibraryDisplayMode.List) {
            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

            remember(isLandscape) { getColumnsForOrientation(isLandscape) }
        } else {
            remember { mutableIntStateOf(0) }
        }

        val onClickManga: (LibraryManga) -> Unit = { onClickManga(category, it) }
        val onLongClickManga: (LibraryManga) -> Unit = { onLongClickManga(category, it) }

        when (displayMode) {
            LibraryDisplayMode.List -> {
                LibraryList(
                    items = items,
                    contentPadding = contentPadding,
                    selection = selection,
                    onClick = onClickManga,
                    onLongClick = onLongClickManga,
                    onClickContinueReading = onClickContinueReading,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    state = listState, // Mango
                )
            }
            LibraryDisplayMode.CompactGrid, LibraryDisplayMode.CoverOnlyGrid -> {
                LibraryCompactGrid(
                    items = items,
                    showTitle = displayMode is LibraryDisplayMode.CompactGrid,
                    columns = columns,
                    contentPadding = contentPadding,
                    selection = selection,
                    onClick = onClickManga,
                    onLongClick = onLongClickManga,
                    onClickContinueReading = onClickContinueReading,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    state = gridState, // Mango
                )
            }
            LibraryDisplayMode.ComfortableGrid -> {
                LibraryComfortableGrid(
                    items = items,
                    columns = columns,
                    contentPadding = contentPadding,
                    selection = selection,
                    onClick = onClickManga,
                    onLongClick = onLongClickManga,
                    onClickContinueReading = onClickContinueReading,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    state = gridState, // Mango
                )
            }
            // KMK -->
            LibraryDisplayMode.ComfortableGridPanorama -> {
                LibraryComfortableGrid(
                    items = items,
                    columns = columns,
                    contentPadding = contentPadding,
                    selection = selection,
                    onClick = onClickManga,
                    onLongClick = onLongClickManga,
                    onClickContinueReading = onClickContinueReading,
                    searchQuery = searchQuery,
                    onGlobalSearchClicked = onGlobalSearchClicked,
                    state = gridState, // Mango
                    usePanoramaCover = true,
                )
            }
            // KMK <--
        }
    }
}

@Composable
private fun LibraryPagerEmptyScreen(
    searchQuery: String?,
    hasActiveFilters: Boolean,
    contentPadding: PaddingValues,
    onGlobalSearchClicked: () -> Unit,
) {
    val msg = when {
        !searchQuery.isNullOrEmpty() -> MR.strings.no_results_found
        hasActiveFilters -> MR.strings.error_no_match
        else -> MR.strings.information_no_manga_category
    }

    Column(
        modifier = Modifier
            .padding(contentPadding + PaddingValues(8.dp))
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        if (!searchQuery.isNullOrEmpty()) {
            GlobalSearchItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
                searchQuery = searchQuery,
                onClick = onGlobalSearchClicked,
            )
        }

        EmptyScreen(
            stringRes = msg,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun LazyGridState.scrollFadeProgress(distancePx: Float): Float =
    if (firstVisibleItemIndex > 0) 1f else (firstVisibleItemScrollOffset / distancePx).coerceIn(0f, 1f)

private fun LazyListState.scrollFadeProgress(distancePx: Float): Float =
    if (firstVisibleItemIndex > 0) 1f else (firstVisibleItemScrollOffset / distancePx).coerceIn(0f, 1f)
