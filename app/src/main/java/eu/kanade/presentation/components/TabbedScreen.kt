package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.browse.BulkFavoriteScreenModel
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TabbedScreen(
    titleRes: StringResource,
    tabs: ImmutableList<TabContent>,
    state: PagerState = rememberPagerState { tabs.size },
    searchQuery: String? = null,
    onChangeSearchQuery: (String?) -> Unit = {},
    // KMK -->
    feedScreenModel: FeedScreenModel,
    bulkFavoriteScreenModel: BulkFavoriteScreenModel,
    // KMK <--
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // KMK -->
    val feedState by feedScreenModel.state.collectAsState()
    val bulkFavoriteState by bulkFavoriteScreenModel.state.collectAsState()
    // KMK <--

    Scaffold(
        topBar = {
            val tab = tabs[state.currentPage]
            val searchEnabled = tab.searchEnabled
            CompositionLocalProvider(LocalToolbarGradient provides false) {
            // KMK -->
            if (bulkFavoriteState.selectionMode) {
                BulkSelectionToolbar(
                    selectedCount = bulkFavoriteState.selection.size,
                    isRunning = bulkFavoriteState.isRunning,
                    onClickClearSelection = bulkFavoriteScreenModel::toggleSelectionMode,
                    onChangeCategoryClick = bulkFavoriteScreenModel::addFavorite,
                    onSelectAll = {
                        feedState.items?.let { result ->
                            result.mapNotNull { it.results }
                                .flatten()
                                .forEach { bulkFavoriteScreenModel.select(it) }
                        }
                    },
                    onReverseSelection = {
                        feedState.items?.let { result ->
                            result.mapNotNull { it.results }
                                .flatten()
                                .let { bulkFavoriteScreenModel.reverseSelection(it) }
                        }
                    },
                )
            } else {
                // KMK <--
                SearchToolbar(
                    titleContent = { AppBarTitle(stringResource(titleRes)) },
                    searchEnabled = searchEnabled,
                    // A tab can bring its own search state (Migrate), otherwise the shared one is used
                    searchQuery = if (searchEnabled) {
                        if (tab.onChangeSearchQuery != null) tab.searchQuery else searchQuery
                    } else {
                        null
                    },
                    onChangeSearchQuery = tab.onChangeSearchQuery ?: onChangeSearchQuery,
                    actions = { AppBarActions(tab.actions) },
                )
            }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        // Tab content scrolls under the toolbar and tab row; one gradient covers both.
        val density = LocalDensity.current
        var tabsHeightPx by remember { mutableIntStateOf(0) }
        val tabsHeight = with(density) { tabsHeightPx.toDp() }
        val toolbarHeight = contentPadding.calculateTopPadding()
        // Mango: one scroll counter per tab, so the scrim tail only shows after scrolling
        val scrollFades = remember(tabs.size) { List(tabs.size) { ScrollFadeTracker() } }
        val fadeDistance = rememberScrollFadeDistance()
        val oldUi = LocalOldUi.current // Mango

        Box(
            modifier = Modifier.padding(
                start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
            ),
        ) {
            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = state,
                verticalAlignment = Alignment.Top,
            ) { page ->
                Box(Modifier.fillMaxSize().nestedScroll(scrollFades[page].connection)) { // Mango
                    tabs[page].content(
                        PaddingValues(
                            top = toolbarHeight + tabsHeight,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                        snackbarHostState,
                    )
                }
            }

            TopBarsScrim(
                height = toolbarHeight + tabsHeight,
                modifier = Modifier.align(Alignment.TopCenter),
                solidHeight = toolbarHeight, // Mango
                tailProgress = {
                    // Old UI: flat bar, static corners would cut the pages while they swipe
                    if (oldUi || tabs.getOrNull(state.currentPage)?.scrimTail == false) {
                        0f
                    } else {
                        scrollFades.getOrNull(state.currentPage)?.progress(fadeDistance) ?: 1f
                    }
                }, // Mango
            )

            // Fixed width floating bar: the tabs share the full width equally
            FloatingTabBar(
                items = tabs.map { FloatingTabItem(title = stringResource(it.titleRes), badge = it.badgeNumber) },
                selectedIndex = state.currentPage,
                onTabClick = { scope.launch { state.animateScrollToPage(it) } },
                fixedWidth = true,
                badgeBackground = true, // Mango: count on its own background, like the Library chips
                selectionPosition = { state.currentPage + state.currentPageOffsetFraction }, // Mango: pill follows the swipe
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = toolbarHeight)
                    .onSizeChanged { tabsHeightPx = it.height },
            )
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val searchQuery: String? = null,
    val onChangeSearchQuery: ((String?) -> Unit)? = null,
    val actions: ImmutableList<AppBar.AppBarAction> = persistentListOf(),
    // Mango: false for tabs that keep their own floating header right under the chips (no gradient tail over it)
    val scrimTail: Boolean = true,
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
)
