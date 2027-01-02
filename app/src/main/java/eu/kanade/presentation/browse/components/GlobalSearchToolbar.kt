package eu.kanade.presentation.browse.components

import mango.look.mangoTopBarGradient
import mango.look.LocalToolbarGradient
import mango.look.FloatingTabItem
import mango.look.FloatingTabBar
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.Keep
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
) {
    // Mango: one gradient over the title bar and the chips
    Column(modifier = Modifier.mangoTopBarGradient(scrollBehavior)) {
        Box {
            CompositionLocalProvider(LocalToolbarGradient provides false) {
            SearchToolbar(
                searchQuery = searchQuery,
                onChangeSearchQuery = onChangeSearchQuery,
                onSearch = onSearch,
                onClickCloseSearch = navigateUp,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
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

        val pinned = stringResource(MR.strings.pinned_sources)
        val all = stringResource(MR.strings.all)
        val hasResults = stringResource(MR.strings.has_results)
        val chips = buildList<Triple<FloatingTabItem, Boolean, () -> Unit>> {
            // TODO: make this UX better; it only applies when triggering a new search
            if (!hideSourceFilter) {
                add(
                    Triple(
                        FloatingTabItem(pinned, icon = MaterialSymbols.Rounded.Keep),
                        sourceFilter == SourceFilter.PinnedOnly,
                    ) { onChangeSearchFilter(SourceFilter.PinnedOnly) },
                )
                add(
                    Triple(
                        FloatingTabItem(all, icon = MaterialSymbols.Rounded.DoneAll),
                        sourceFilter == SourceFilter.All,
                    ) { onChangeSearchFilter(SourceFilter.All) },
                )
            }
            add(
                Triple(
                    FloatingTabItem(hasResults, icon = MaterialSymbols.Rounded.FilterList),
                    onlyShowHasResults,
                    onToggleResults,
                ),
            )
        }
        FloatingTabBar(
            items = chips.map { it.first },
            selectedIndex = -1,
            selectedIndices = chips.indices.filter { chips[it].second }.toSet(),
            onTabClick = { chips[it].third() },
        )
    }
}
