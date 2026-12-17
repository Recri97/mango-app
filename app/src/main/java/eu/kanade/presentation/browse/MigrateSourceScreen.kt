package eu.kanade.presentation.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import eu.kanade.domain.source.interactor.SetMigrateSorting
import eu.kanade.domain.source.model.installedExtension
import eu.kanade.presentation.browse.components.BaseSourceItem
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.components.AnimatedFloatingSearchBox
import eu.kanade.presentation.components.SOURCE_SEARCH_BOX_HEIGHT
import eu.kanade.presentation.components.StatusBarScrim
import eu.kanade.presentation.components.rememberScrollFadeDistance
import eu.kanade.presentation.util.animateItemFastScroll
import eu.kanade.tachiyomi.ui.browse.migration.sources.MigrateSourceScreenModel
import eu.kanade.tachiyomi.util.system.copyToClipboard
import exh.source.ExhPreferences
import exh.source.eHentaiSourceIds
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.domain.source.model.Source
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.Badge
import tachiyomi.presentation.core.components.BadgeGroup
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.icons.FlagEmoji
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.secondaryItemAlpha
import kotlin.math.roundToInt
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun MigrateSourceScreen(
    state: MigrateSourceScreenModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onToggleSortingDirection: () -> Unit,
    onToggleSortingMode: () -> Unit,
    // KMK -->
    onChangeSearchQuery: (String?) -> Unit,
    // KMK <--
) {
    val context = LocalContext.current
    when {
        state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))
        // KMK -->
        state.searchQuery == null &&
            // KMK <--
            state.isEmpty -> EmptyScreen(
            stringRes = MR.strings.information_empty_library,
            modifier = Modifier.padding(contentPadding),
        )
        else ->
            MigrateSourceList(
                list = state.items,
                contentPadding = contentPadding,
                onClickItem = onClickItem,
                onLongClickItem = { source ->
                    val sourceId = source.id.toString()
                    context.copyToClipboard(sourceId, sourceId)
                },
                sortingMode = state.sortingMode,
                onToggleSortingMode = onToggleSortingMode,
                sortingDirection = state.sortingDirection,
                onToggleSortingDirection = onToggleSortingDirection,
                // KMK -->
                state = state,
                onChangeSearchQuery = onChangeSearchQuery,
                // KMK <--
            )
    }
}

@Composable
private fun MigrateSourceList(
    list: ImmutableList<Pair<Source, Long>>,
    contentPadding: PaddingValues,
    onClickItem: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
    sortingMode: SetMigrateSorting.Mode,
    onToggleSortingMode: () -> Unit,
    sortingDirection: SetMigrateSorting.Direction,
    onToggleSortingDirection: () -> Unit,
    // KMK -->
    state: MigrateSourceScreenModel.State,
    onChangeSearchQuery: (String?) -> Unit,
    // KMK <--
) {
    // KMK -->
    val lazyListState = rememberLazyListState()
    var filterObsoleteSource by rememberSaveable { mutableStateOf(false) }
    val isHentaiEnabled = remember { Injekt.get<ExhPreferences>().isHentaiEnabled.get() }

    BackHandler(enabled = !state.searchQuery.isNullOrBlank()) {
        onChangeSearchQuery("")
    }

    // The list scrolls under the toolbar and tab row (TabbedScreen draws their gradient); the sort row
    // and the search box float over it without a solid background.
    val toolbarTop = contentPadding.calculateTopPadding()
    Box(
        modifier = Modifier.padding(
            start = contentPadding.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current),
            end = contentPadding.calculateEndPadding(androidx.compose.ui.platform.LocalLayoutDirection.current),
        ),
    ) {
        val density = LocalDensity.current
        val searchBoxHeight = androidx.compose.ui.unit.Dp(0f)
        var headerHeightPx by remember { mutableIntStateOf(0) }
        // Mango: same progress as the bar's gradient tail (0 before scrolling, 1 after TAIL of scrolling)
        val fadeDistance = rememberScrollFadeDistance()
        val tailProgress by remember(lazyListState, fadeDistance) {
            derivedStateOf {
                if (lazyListState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (lazyListState.firstVisibleItemScrollOffset / fadeDistance).coerceIn(0f, 1f)
                }
            }
        }
        val headerHeight = with(density) { headerHeightPx.toDp() }

            FastScrollLazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = toolbarTop + headerHeight + searchBoxHeight,
                    bottom = contentPadding.calculateBottomPadding(),
                ),
                // KMK <--
            ) {
                val shownList = list.filter {
                    !filterObsoleteSource ||
                        (
                            it.first.installedExtension?.isObsolete != false &&
                                (!isHentaiEnabled || it.first.id !in eHentaiSourceIds)
                            )
                }
                itemsIndexed(
                    items = shownList,
                    key = { index, (source, _) -> "migrate-${source.id}-${index == 0}-${index == shownList.lastIndex}" }, // Mango
                ) { index, (source, count) ->
                    MigrateSourceItem(
                        // KMK -->
                        // modifier = Modifier.animateItem(),
                        modifier = Modifier.animateItemFastScroll().then(
                            eu.kanade.presentation.components.cardItemModifier(
                                first = index == 0,
                                last = index == shownList.lastIndex,
                            ),
                        ),
                        // KMK <--
                        source = source,
                        count = count,
                        onClickItem = { onClickItem(source) },
                        onLongClickItem = { onLongClickItem(source) },
                    )
                }
            }


        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Mango: right under the bar before scrolling; while scrolling it slides down below the bar's
                // gradient tail so the text and the icons are never covered by it
                .padding(top = toolbarTop)
                .offset { IntOffset(0, (StatusBarScrim.TAIL.toPx() * tailProgress).roundToInt()) },
        ) {
        Row(
            modifier = Modifier
                .onSizeChanged { headerHeightPx = it.height }
                // Mango: soft page-coloured backdrop (only once scrolled) so the rows do not show through the text
                .background(
                    Brush.verticalGradient(
                        0f to MaterialTheme.colorScheme.background.copy(alpha = 0.96f * tailProgress),
                        0.8f to MaterialTheme.colorScheme.background.copy(alpha = 0.9f * tailProgress),
                        1f to Color.Transparent,
                    ),
                )
                .padding(start = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(MR.strings.migration_selection_prompt),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.header,
                // Mango: same weight and colour as the other headers
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )

            // KMK -->
            IconButton(onClick = { filterObsoleteSource = !filterObsoleteSource }) {
                Icon(
                    Icons.Outlined.NewReleases,
                    contentDescription = stringResource(MR.strings.ext_obsolete),
                    tint = MaterialTheme.colorScheme.error
                        .takeIf { filterObsoleteSource } ?: LocalContentColor.current,
                )
            }
            // KMK <--
            IconButton(onClick = onToggleSortingMode) {
                when (sortingMode) {
                    SetMigrateSorting.Mode.ALPHABETICAL -> Icon(
                        Icons.Outlined.SortByAlpha,
                        contentDescription = stringResource(MR.strings.action_sort_alpha),
                    )
                    SetMigrateSorting.Mode.TOTAL -> Icon(
                        Icons.Outlined.Numbers,
                        contentDescription = stringResource(MR.strings.action_sort_count),
                    )
                }
            }
            IconButton(onClick = onToggleSortingDirection) {
                when (sortingDirection) {
                    SetMigrateSorting.Direction.ASCENDING -> Icon(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = stringResource(MR.strings.action_asc),
                    )
                    SetMigrateSorting.Direction.DESCENDING -> Icon(
                        Icons.Outlined.ArrowDownward,
                        contentDescription = stringResource(MR.strings.action_desc),
                    )
                }
            }
        }


        }
    }
}

@Composable
private fun MigrateSourceItem(
    source: Source,
    count: Long,
    onClickItem: () -> Unit,
    onLongClickItem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseSourceItem(
        modifier = modifier,
        source = source,
        showLanguageInContent = source.lang != "",
        onClickItem = onClickItem,
        onLongClickItem = onLongClickItem,
        icon = { SourceIcon(source = source) },
        action = {
            BadgeGroup {
                Badge(text = "$count")
            }
        },
        content = { _, sourceLangString, /* KMK --> */ lang /* KMK <-- */ ->
            Column(
                modifier = Modifier
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .weight(1f),
            ) {
                Text(
                    text = source.name.ifBlank { source.id.toString() },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (sourceLangString != null) {
                        Text(
                            modifier = Modifier.secondaryItemAlpha(),
                            text = /* KMK --> */ FlagEmoji.getEmojiLangFlag(lang) + " " + /* KMK <-- */
                                sourceLangString,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (source.isStub) {
                        Text(
                            modifier = Modifier.secondaryItemAlpha(),
                            text = stringResource(MR.strings.not_installed),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        // KMK -->
                    } else if (source.installedExtension?.isObsolete == true) {
                        Text(
                            modifier = Modifier.secondaryItemAlpha(),
                            text = stringResource(MR.strings.ext_obsolete),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        // KMK <--
                    }
                }
            }
        },
    )
}
