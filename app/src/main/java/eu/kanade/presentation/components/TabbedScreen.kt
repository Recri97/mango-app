package eu.kanade.presentation.components

import mango.look.mangoClassicCorners
import mango.look.mangoTopBarGradient
import mango.look.LocalToolbarGradient
import mango.look.FloatingTabItem
import mango.look.FloatingTabBar
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TabbedScreen(
    titleRes: StringResource,
    tabs: List<TabContent>,
    state: PagerState = rememberPagerState { tabs.size },
    searchQuery: String? = null,
    onChangeSearchQuery: (String?) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val barScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState()) // Mango:

    Scaffold(
        topBarScrollBehavior = barScrollBehavior,
        topBar = { scrollBehavior ->
            val tab = tabs[state.currentPage]
            val searchEnabled = tab.searchEnabled

            // Mango: title bar and chips share one gradient
            Column(modifier = Modifier.mangoTopBarGradient(scrollBehavior, corners = false)) {
                CompositionLocalProvider(LocalToolbarGradient provides false) {
                    SearchToolbar(
                        titleContent = { AppBarTitle(stringResource(titleRes)) },
                        searchEnabled = searchEnabled,
                        searchQuery = if (searchEnabled) searchQuery else null,
                        onChangeSearchQuery = onChangeSearchQuery,
                        actions = { AppBarActions(tab.actions) },
                        scrollBehavior = scrollBehavior,
                    )
                }
                FloatingTabBar(
                    items = tabs.map { FloatingTabItem(stringResource(it.titleRes), it.badgeNumber) },
                    selectedIndex = state.currentPage,
                    onTabClick = { scope.launch { state.animateScrollToPage(it) } },
                    fixedWidth = true,
                    badgeBackground = true,
                    selectionPosition = { state.currentPage + state.currentPageOffsetFraction },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = state,
            verticalAlignment = Alignment.Top,
        ) { page ->
            // Mango: classic corners move with the page
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .mangoClassicCorners(barScrollBehavior, contentPadding.calculateTopPadding()),
            ) {
                tabs[page].content(contentPadding, snackbarHostState)
            }
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
)
