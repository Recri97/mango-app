package eu.kanade.tachiyomi.ui.recents

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.domain.manga.interactor.UpdateManga
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.LocalRecentsTitle
import eu.kanade.presentation.components.LocalRecentsToolbarModifier
import eu.kanade.presentation.components.RecentsBackHandler
import eu.kanade.presentation.components.RecentsFloatingTabs
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.cardItemModifier
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.library.DeleteLibraryMangaDialog
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.util.animateItemFastScroll
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.source.online.all.MergedSource
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.util.lang.toTimestampString
import eu.kanade.tachiyomi.util.removeCovers
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.domain.manga.interactor.GetFavorites
import tachiyomi.domain.manga.interactor.GetMergedMangaById
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaUpdate
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.selectedBackground
import tachiyomi.source.local.isLocal
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.Date

// Mango -->
/** First page of the Recents tab: library entries, the most recently added first. */
@Composable
internal fun Screen.NewlyAddedPage() {
    val navigator = LocalNavigator.currentOrThrow
    val screenModel = rememberScreenModel { NewlyAddedScreenModel() }
    val searchQuery by screenModel.searchQuery.collectAsState()
    val mangaList by screenModel.mangaList.collectAsState()
    val selection by screenModel.selection.collectAsState()
    val selecting by screenModel.selecting.collectAsState()
    val toDelete by screenModel.toDelete.collectAsState()
    val haptic = LocalHapticFeedback.current

    RecentsBackHandler(selecting = selecting, onBack = screenModel::clearSelection)

    toDelete?.let { manga ->
        DeleteLibraryMangaDialog(
            containsLocalManga = manga.any(Manga::isLocal),
            onDismissRequest = screenModel::dismissDelete,
            onConfirm = { fromLibrary, downloads -> screenModel.remove(manga, fromLibrary, downloads) },
        )
    }

    Scaffold(
        topBar = { scrollBehavior ->
            if (selecting) {
                AppBar(
                    modifier = LocalRecentsToolbarModifier.current,
                    titleContent = { AppBarTitle("${selection.size}") },
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_select_all),
                                    icon = MaterialSymbols.Rounded.SelectAll,
                                    onClick = screenModel::selectAll,
                                ),
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_select_inverse),
                                    icon = MaterialSymbols.Rounded.FlipToBack,
                                    onClick = screenModel::invertSelection,
                                ),
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_remove),
                                    icon = MaterialSymbols.Rounded.Delete,
                                    onClick = { screenModel.askDelete(selection.values.toList()) },
                                    enabled = selection.isNotEmpty(),
                                ),
                            ),
                        )
                    },
                    isActionMode = true,
                    onCancelActionMode = screenModel::clearSelection,
                )
            } else {
                SearchToolbar(
                    modifier = LocalRecentsToolbarModifier.current,
                    titleContent = {
                        val recentsTitle = LocalRecentsTitle.current
                        if (recentsTitle != null) {
                            recentsTitle()
                        } else {
                            AppBarTitle(stringResource(KMR.strings.label_newly_added))
                        }
                    },
                    searchQuery = searchQuery,
                    onChangeSearchQuery = screenModel::search,
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_remove),
                                    icon = MaterialSymbols.Rounded.Checklist,
                                    onClick = screenModel::startSelection,
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { scaffoldPadding ->
        RecentsFloatingTabs(scaffoldPadding) { contentPadding ->
            val list = mangaList
            when {
                list == null -> LoadingScreen(Modifier.padding(contentPadding))
                list.isEmpty() -> EmptyScreen(
                    stringRes = if (searchQuery.isNullOrEmpty()) {
                        MR.strings.information_empty_library
                    } else {
                        MR.strings.no_results_found
                    },
                    modifier = Modifier.padding(contentPadding),
                )
                else -> {
                    // One group per day, like History
                    val groups = remember(list) { list.groupBy { it.dateAdded.toLocalDate() }.toList() }
                    FastScrollLazyColumn(contentPadding = contentPadding) {
                        groups.forEach { (date, entries) ->
                            item(key = "added-header-$date", contentType = "header") {
                                ListGroupHeader(
                                    modifier = Modifier.animateItemFastScroll(),
                                    text = relativeDateText(date),
                                )
                            }
                            entries.forEachIndexed { index, manga ->
                                item(key = "added-${manga.id}", contentType = "item") {
                                    // Mango: build the row again when its place in the card changes, so the
                                    // corners cannot keep the old shape after an entry is added or removed
                                    val first = index == 0
                                    val last = index == entries.lastIndex
                                    key(first, last) {
                                        NewlyAddedItem(
                                            manga = manga,
                                            selected = manga.id in selection,
                                            onClick = {
                                                if (selecting) {
                                                    screenModel.toggle(manga)
                                                } else {
                                                    navigator.push(MangaScreen(manga.id))
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                screenModel.toggle(manga)
                                            },
                                            onClickDelete = { screenModel.askDelete(listOf(manga)) },
                                            modifier = Modifier.animateItemFastScroll().then(
                                                cardItemModifier(first = first, last = last),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewlyAddedItem(
    manga: Manga,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onClickDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .selectedBackground(selected)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .height(84.dp) // Same height as a History row
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Book(
            modifier = Modifier.fillMaxHeight(),
            data = remember(manga) { manga.asMangaCover() },
            shape = RoundedCornerShape(12.dp),
            size = MangaCover.Size.Medium,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = MaterialTheme.padding.medium, end = MaterialTheme.padding.small),
        ) {
            Text(
                text = manga.title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = remember(manga.dateAdded) { Date(manga.dateAdded).toTimestampString() },
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        IconButton(
            onClick = onClickDelete,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, // Same circle as History
            ),
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Delete,
                contentDescription = stringResource(MR.strings.action_remove),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private class NewlyAddedScreenModel(
    getFavorites: GetFavorites = Injekt.get(),
    private val updateManga: UpdateManga = Injekt.get(),
    private val coverCache: CoverCache = Injekt.get(),
    private val sourceManager: SourceManager = Injekt.get(),
    private val downloadManager: DownloadManager = Injekt.get(),
    private val getMergedMangaById: GetMergedMangaById = Injekt.get(),
) : ScreenModel {

    private val query = MutableStateFlow<String?>(null)
    val searchQuery = query.asStateFlow()

    /** Null while loading. */
    val mangaList = combine(getFavorites.subscribeByDateAdded(), query) { favorites, search ->
        if (search.isNullOrBlank()) {
            favorites
        } else {
            favorites.filter { it.title.contains(search.trim(), ignoreCase = true) }
        }
    }
        .stateIn(screenModelScope, SharingStarted.WhileSubscribed(5000), null as List<Manga>?)

    fun search(value: String?) {
        query.value = value
    }

    private val selectingState = MutableStateFlow(false)
    val selecting = selectingState.asStateFlow()

    private val selectionState = MutableStateFlow(emptyMap<Long, Manga>())
    val selection = selectionState.asStateFlow()

    private val toDeleteState = MutableStateFlow<List<Manga>?>(null)

    /** Entries waiting for the confirmation popup. */
    val toDelete = toDeleteState.asStateFlow()

    fun startSelection() {
        selectingState.value = true
    }

    fun clearSelection() {
        selectingState.value = false
        selectionState.value = emptyMap()
    }

    fun toggle(manga: Manga) {
        selectingState.value = true
        selectionState.update { if (manga.id in it) it - manga.id else it + (manga.id to manga) }
    }

    // Both only touch the entries that the search currently shows
    fun selectAll() {
        val visible = mangaList.value.orEmpty()
        selectionState.update { it + visible.associateBy { manga -> manga.id } }
    }

    fun invertSelection() {
        mangaList.value.orEmpty().forEach(::toggle)
    }

    fun askDelete(manga: List<Manga>) {
        toDeleteState.value = manga
    }

    fun dismissDelete() {
        toDeleteState.value = null
    }

    /** Same steps as removing from the Library. */
    fun remove(mangas: List<Manga>, fromLibrary: Boolean, downloads: Boolean) {
        clearSelection()
        screenModelScope.launchNonCancellable {
            if (fromLibrary) {
                updateManga.awaitAll(
                    mangas.map {
                        it.removeCovers(coverCache)
                        MangaUpdate(id = it.id, favorite = false)
                    },
                )
            }
            if (downloads) {
                mangas.forEach { manga ->
                    val source = sourceManager.get(manga.source) as? HttpSource ?: return@forEach
                    if (source is MergedSource) {
                        getMergedMangaById.await(manga.id).forEach merge@{ merged ->
                            val mergedSource = sourceManager.getOrStub(merged.source) as? HttpSource ?: return@merge
                            downloadManager.deleteManga(merged, mergedSource)
                        }
                    } else {
                        downloadManager.deleteManga(manga, source)
                    }
                }
            }
        }
    }
}
// Mango <--
