package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.FloatingTabBar
import eu.kanade.presentation.components.FloatingTabItem
import eu.kanade.presentation.components.oldUiScrolledColor
import eu.kanade.presentation.components.LocalToolbarGradient
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.rememberScrollFade
import eu.kanade.presentation.components.toolbarFadeColor
import eu.kanade.presentation.components.topBarGradient
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import kotlinx.collections.immutable.persistentListOf
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun GlobalSearchToolbar(
    searchQuery: String?,
    progress: Int,
    total: Int,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    hideSourceFilter: Boolean,
    sourceFilter: SourceFilter,
    onChangeSearchFilter: (SourceFilter) -> Unit,
    onlyShowHasResults: Boolean,
    onToggleResults: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    // KMK -->
    toggleSelectionMode: () -> Unit,
    isRunning: Boolean,
    hasPinnedSources: Boolean,
    // KMK <--
) {
    // Mango --> one gradient over the search bar and the chips, the results scroll under it
    val tailProgress = rememberScrollFade(scrollBehavior)
    Column(
        modifier = Modifier.topBarGradient(
            toolbarFadeColor(),
            tailProgress = tailProgress,
            scrolledColor = oldUiScrolledColor(), // Mango
        ),
    ) {
        Box {
            CompositionLocalProvider(LocalToolbarGradient provides false) {
                // Mango <--
                SearchToolbar(
                    searchQuery = searchQuery,
                    onChangeSearchQuery = onChangeSearchQuery,
                    onSearch = onSearch,
                    onClickCloseSearch = navigateUp,
                    navigateUp = navigateUp,
                    scrollBehavior = scrollBehavior,
                    // KMK -->
                    actions = {
                        AppBarActions(
                            actions = persistentListOf(
                                bulkSelectionButton(isRunning, toggleSelectionMode),
                            ),
                        )
                    },
                    // KMK <--
                )
            }
            if (progress in 1..<total) {
                LinearProgressIndicator(
                    progress = { progress / total.toFloat() },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(),
                )
            }
        }

        // Mango: same chips as Popular / Latest / Filter in a source
        val chips = buildList {
            if (!hideSourceFilter) {
                if (hasPinnedSources) {
                    add(
                        SearchChip(
                            item = FloatingTabItem(
                                title = stringResource(MR.strings.pinned_sources),
                                icon = MaterialSymbols.Rounded.Keep,
                            ),
                            selected = sourceFilter == SourceFilter.PinnedOnly,
                            onClick = { onChangeSearchFilter(SourceFilter.PinnedOnly) },
                        ),
                    )
                }
                add(
                    SearchChip(
                        item = FloatingTabItem(
                            title = stringResource(MR.strings.all),
                            icon = MaterialSymbols.Rounded.DoneAll,
                            weight = 0.6f, // Mango: narrower, so "Has results" is not cut off
                        ),
                        selected = sourceFilter == SourceFilter.All,
                        onClick = { onChangeSearchFilter(SourceFilter.All) },
                    ),
                )
            }
            add(
                SearchChip(
                    item = FloatingTabItem(
                        title = stringResource(MR.strings.has_results),
                        icon = MaterialSymbols.Rounded.FilterList,
                    ),
                    selected = onlyShowHasResults,
                    onClick = { onToggleResults() },
                ),
            )
        }
        FloatingTabBar(
            items = chips.map { it.item },
            selectedIndex = -1,
            fixedWidth = true, // Mango: chips share the full width
            selectedIndices = chips.withIndex().filter { it.value.selected }.map { it.index }.toSet(),
            onTabClick = { chips[it].onClick() },
        )
    }
}

private class SearchChip(
    val item: FloatingTabItem,
    val selected: Boolean,
    val onClick: () -> Unit,
)
