package eu.kanade.presentation.library.components

import mango.look.FloatingTabItem
import mango.look.FloatingTabBar
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import eu.kanade.presentation.category.visualName
import tachiyomi.domain.category.model.Category

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getItemCountForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    // Mango: chips instead of the tab row
    FloatingTabBar(
        items = categories.map { FloatingTabItem(it.visualName, getItemCountForCategory(it)) },
        selectedIndex = currentPageIndex,
        onTabClick = onTabItemClick,
        badgeBackground = true,
        selectionPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
    )
}
