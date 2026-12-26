package eu.kanade.presentation.updates

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.LocalRecentsTitle
import eu.kanade.presentation.components.LocalRecentsToolbarModifier
import eu.kanade.presentation.components.RecentsBackHandler
import eu.kanade.presentation.components.RecentsFloatingTabs
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.toolbarButtonContentColor
import eu.kanade.presentation.manga.components.ChapterDownloadAction
import eu.kanade.presentation.manga.components.MangaBottomActionMenu
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import eu.kanade.tachiyomi.ui.updates.UpdatesScreenModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.active
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

@Composable
fun UpdateScreen(
    state: UpdatesScreenModel.State,
    snackbarHostState: SnackbarHostState,
    lastUpdated: Long,
    // SY -->
    preserveReadingPosition: Boolean,
    // SY <--
    onClickCover: (UpdatesItem) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onCalendarClicked: () -> Unit,
    onUpdateLibrary: () -> Boolean,
    onDownloadChapter: (List<UpdatesItem>, ChapterDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<UpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<UpdatesItem>, read: Boolean) -> Unit,
    onMultiDeleteClicked: (List<UpdatesItem>) -> Unit,
    // KMK -->
    updateSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    updateSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    onUpdateSwipe: (UpdatesItem, LibraryPreferences.ChapterSwipeAction) -> Unit,
    // KMK <--
    onUpdateSelected: (UpdatesItem, /* KMK --> */ UpdatesScreenModel.UpdateSelectionOptions /* KMK <-- */) -> Unit,
    onOpenChapter: (UpdatesItem) -> Unit,
    onFilterClicked: () -> Unit,
    hasActiveFilters: Boolean,
    // KMK -->
    usePanoramaCover: Boolean,
    collapseToggle: (key: String) -> Unit,
    // KMK <--
    // Mango -->
    onSearchQueryChange: (String?) -> Unit,
    onToggleSelectionMode: () -> Unit,
    // Mango <--
) {
    RecentsBackHandler(selecting = state.selectionMode) { // Mango
        onSelectAll(false)
    }

    Scaffold(
        topBar = { scrollBehavior ->
            UpdatesAppBar(
                onCalendarClicked = { onCalendarClicked() },
                searchQuery = state.searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                selectionMode = state.selectionMode,
                onToggleSelectionMode = onToggleSelectionMode,
                onFilterClicked = { onFilterClicked() },
                hasFilters = hasActiveFilters,
                actionModeCounter = state.selected.size,
                onSelectAll = { onSelectAll(true) },
                onInvertSelection = { onInvertSelection() },
                onCancelActionMode = { onSelectAll(false) },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            UpdatesBottomBar(
                selected = state.selected,
                onDownloadChapter = onDownloadChapter,
                onMultiBookmarkClicked = onMultiBookmarkClicked,
                onMultiMarkAsReadClicked = onMultiMarkAsReadClicked,
                onMultiDeleteClicked = onMultiDeleteClicked,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { scaffoldPadding ->
        RecentsFloatingTabs(scaffoldPadding) { contentPadding ->
        if (state.isLoading) {
            LoadingScreen(Modifier.padding(contentPadding))
        } else {
            val scope = rememberCoroutineScope()
            var isRefreshing by remember { mutableStateOf(false) }
            // KMK -->
            val uiModels = remember(state.items, state.searchQuery) { state.getUiModel() }
            // KMK <--

            // Mango: also around the empty list, as pulling down is now the only update button here
            PullRefresh(
                refreshing = isRefreshing,
                onRefresh = {
                    val started = onUpdateLibrary()
                    if (!started) return@PullRefresh
                    scope.launch {
                        // Fake refresh status but hide it after a second as it's a long running task
                        isRefreshing = true
                        delay(1.seconds)
                        isRefreshing = false
                    }
                },
                enabled = !state.selectionMode,
                indicatorPadding = contentPadding,
            ) {
                if (uiModels.isEmpty()) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            EmptyScreen(
                                stringRes = if (state.searchQuery.isNullOrBlank()) {
                                    MR.strings.information_no_recent
                                } else {
                                    MR.strings.no_results_found
                                },
                                modifier = Modifier.fillParentMaxSize().padding(contentPadding),
                            )
                        }
                    }
                } else {
                    FastScrollLazyColumn(
                        contentPadding = contentPadding,
                    ) {
                        updatesLastUpdatedItem(lastUpdated)

                        updatesUiItems(
                            // KMK -->
                            uiModels = uiModels,
                            expandedState = state.expandedState,
                            collapseToggle = collapseToggle,
                            usePanoramaCover = usePanoramaCover,
                            // KMK <--
                            selectionMode = state.selectionMode,
                            // SY -->
                            preserveReadingPosition = preserveReadingPosition,
                            // SY <--
                            onUpdateSelected = onUpdateSelected,
                            onClickCover = onClickCover,
                            onClickUpdate = onOpenChapter,
                            onDownloadChapter = onDownloadChapter,
                            // KMK -->
                            updateSwipeStartAction = updateSwipeStartAction,
                            updateSwipeEndAction = updateSwipeEndAction,
                            onUpdateSwipe = onUpdateSwipe,
                            // KMK <--
                        )
                    }
                }
            }
        }

        }
    }
}

@Composable
private fun UpdatesAppBar(
    onCalendarClicked: () -> Unit,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    selectionMode: Boolean,
    onToggleSelectionMode: () -> Unit,
    onFilterClicked: () -> Unit,
    hasFilters: Boolean,
    // For action mode
    actionModeCounter: Int,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    onCancelActionMode: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    // Mango: same buttons as History (search, filter, upcoming, select)
    if (selectionMode) {
        AppBar(
            modifier = LocalRecentsToolbarModifier.current,
            titleContent = { AppBarTitle("$actionModeCounter") },
            actions = {
                AppBarActions(
                    persistentListOf(
                        AppBar.Action(
                            title = stringResource(MR.strings.action_select_all),
                            icon = MaterialSymbols.Rounded.SelectAll,
                            onClick = onSelectAll,
                        ),
                        AppBar.Action(
                            title = stringResource(MR.strings.action_select_inverse),
                            icon = MaterialSymbols.Rounded.FlipToBack,
                            onClick = onInvertSelection,
                        ),
                    ),
                )
            },
            isActionMode = true,
            onCancelActionMode = onCancelActionMode,
            scrollBehavior = scrollBehavior,
        )
    } else {
        SearchToolbar(
            modifier = LocalRecentsToolbarModifier.current,
            titleContent = {
                val recentsTitle = LocalRecentsTitle.current
                if (recentsTitle != null) {
                    recentsTitle()
                } else {
                    AppBarTitle(stringResource(MR.strings.label_recent_updates))
                }
            },
            searchQuery = searchQuery,
            onChangeSearchQuery = onSearchQueryChange,
            actions = {
                AppBarActions(
                    persistentListOf(
                        AppBar.Action(
                            title = stringResource(MR.strings.action_filter),
                            icon = MaterialSymbols.Rounded.FilterList,
                            iconTint = if (hasFilters) MaterialTheme.colorScheme.active else toolbarButtonContentColor(),
                            onClick = onFilterClicked,
                        ),
                        AppBar.Action(
                            title = stringResource(MR.strings.action_view_upcoming),
                            icon = MaterialSymbols.Rounded.CalendarMonth,
                            onClick = onCalendarClicked,
                        ),
                        AppBar.Action(
                            title = stringResource(MR.strings.action_select_all),
                            icon = MaterialSymbols.Rounded.Checklist,
                            onClick = onToggleSelectionMode,
                        ),
                    ),
                )
            },
            scrollBehavior = scrollBehavior,
        )
    }
}

@Composable
private fun UpdatesBottomBar(
    selected: List<UpdatesItem>,
    onDownloadChapter: (List<UpdatesItem>, ChapterDownloadAction) -> Unit,
    onMultiBookmarkClicked: (List<UpdatesItem>, bookmark: Boolean) -> Unit,
    onMultiMarkAsReadClicked: (List<UpdatesItem>, read: Boolean) -> Unit,
    onMultiDeleteClicked: (List<UpdatesItem>) -> Unit,
) {
    MangaBottomActionMenu(
        visible = selected.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        onBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected, true)
        }.takeIf { selected.fastAny { !it.update.bookmark } },
        onRemoveBookmarkClicked = {
            onMultiBookmarkClicked.invoke(selected, false)
        }.takeIf { selected.fastAll { it.update.bookmark } },
        onMarkAsReadClicked = {
            onMultiMarkAsReadClicked(selected, true)
        }.takeIf { selected.fastAny { !it.update.read } },
        onMarkAsUnreadClicked = {
            onMultiMarkAsReadClicked(selected, false)
        }.takeIf { selected.fastAny { it.update.read || it.update.lastPageRead > 0L } },
        onDownloadClicked = {
            onDownloadChapter(selected, ChapterDownloadAction.START)
        }.takeIf {
            selected.fastAny { it.downloadStateProvider() != Download.State.DOWNLOADED }
        },
        onDeleteClicked = {
            onMultiDeleteClicked(selected)
        }.takeIf { selected.fastAny { it.downloadStateProvider() == Download.State.DOWNLOADED } },
    )
}

sealed interface UpdatesUiModel {
    data class Header(val date: LocalDate, val mangaCount: Int) : UpdatesUiModel
    open class Item(open val item: UpdatesItem, open val isExpandable: Boolean = false) : UpdatesUiModel

    // KMK -->
    /** The first [Item] in a group of chapters from same manga */
    data class Leader(override val item: UpdatesItem, override val isExpandable: Boolean) : Item(item)
    // KMK <--
}
