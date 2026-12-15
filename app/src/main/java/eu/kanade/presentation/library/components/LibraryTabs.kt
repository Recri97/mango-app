package eu.kanade.presentation.library.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.components.FloatingTabBar
import eu.kanade.presentation.components.FloatingTabItem
import tachiyomi.domain.category.model.Category

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getItemCountForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    // Floating bar: as wide as the category names, centred, scrolls when it does not fit
    FloatingTabBar(
        items = categories.map { FloatingTabItem(title = it.visualName, badge = getItemCountForCategory(it)) },
        selectedIndex = currentPageIndex,
        onTabClick = onTabItemClick,
        chipHeight = 40.dp, // Mango
        badgeBackground = true, // Mango
        selectionPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction }, // Mango
    )
}
