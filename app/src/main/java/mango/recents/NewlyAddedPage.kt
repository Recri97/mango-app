package mango.recents

import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.platform.LocalLocale
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.util.lang.toTimestampString
import mango.look.RowCoverShape
import tachiyomi.presentation.core.util.collectAsState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.library.DeleteLibraryMangaDialog
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.util.removeCovers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.AppGraph
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.FlipToBack
import mihon.icons.materialsymbols.rounded.SelectAll
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaUpdate
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.selectedBackground
import tachiyomi.source.local.isLocal
import mango.look.mangoCard

/** The list of the last visit, shown at once while the database is read again. Lives as long as the app. */
private var cachedLibrary: List<Manga>? = null

/** First page of Recents: library entries, the most recently added first, one group per day. */
@Composable
fun NewlyAddedPage() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val library by produceState(initialValue = cachedLibrary) {
        context.appGraph.getLibraryManga.subscribe().collect { entries ->
            val sorted = entries.map { it.manga }.distinctBy { it.id }.sortedByDescending { it.favoriteAt }
            cachedLibrary = sorted
            value = sorted
            (context as? MainActivity)?.ready = true
        }
    }
    val all = library
    val shown = remember(all, query) {
        val text = query?.trim().orEmpty()
        if (text.isEmpty()) all.orEmpty() else all.orEmpty().filter { it.title.contains(text, ignoreCase = true) }
    }
    val haptic = LocalHapticFeedback.current
    // Removal has to finish even when this page is closed meanwhile
    val removalScope = rememberCoroutineScope()
    var selecting by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf(emptySet<Long>()) }
    var toDelete by remember { mutableStateOf<List<Manga>?>(null) }
    val selected = all.orEmpty().filter { it.id in selection }
    val clearSelection = {
        selecting = false
        selection = emptySet()
    }
    val toggle = { manga: Manga ->
        selecting = true
        selection = if (manga.id in selection) selection - manga.id else selection + manga.id
    }

    BackHandler(enabled = selecting) { clearSelection() }

    toDelete?.let { mangas ->
        DeleteLibraryMangaDialog(
            containsLocalManga = mangas.any(Manga::isLocal),
            onDismissRequest = { toDelete = null },
            onConfirm = { fromLibrary, downloads ->
                clearSelection()
                removalScope.removeMangas(context.appGraph, mangas, fromLibrary, downloads)
            },
        )
    }

    Scaffold(
        topBar = { scrollBehavior ->
            RecentsTopBar(scrollBehavior, selecting = selecting) { recentsTitle ->
                if (selecting) {
                    AppBar(
                        titleContent = { AppBarTitle(selected.size.toString()) },
                        actions = {
                            AppBarActions(
                                listOf(
                                    // Both only touch the entries which the search currently shows
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_all),
                                        icon = MaterialSymbols.Rounded.SelectAll,
                                        onClick = { selection = selection + shown.map { it.id } },
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_inverse),
                                        icon = MaterialSymbols.Rounded.FlipToBack,
                                        onClick = { shown.forEach(toggle) },
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_remove),
                                        icon = MaterialSymbols.Rounded.Delete,
                                        onClick = { toDelete = selected },
                                        enabled = selected.isNotEmpty(),
                                    ),
                                ),
                            )
                        },
                        isActionMode = true,
                        onCancelActionMode = clearSelection,
                        scrollBehavior = scrollBehavior,
                    )
                } else {
                    SearchToolbar(
                        titleContent = {
                            AppBarTitle(recentsTitle ?: stringResource(MR.strings.label_newly_added))
                        },
                        searchQuery = query,
                        onChangeSearchQuery = { query = it },
                        actions = {
                            AppBarActions(
                                listOf(
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_remove),
                                        icon = MaterialSymbols.Rounded.DoneAll,
                                        onClick = { selecting = true },
                                    ),
                                ),
                            )
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        },
    ) { contentPadding ->
        if (all == null) {
            LoadingScreen(Modifier.padding(contentPadding))
            return@Scaffold
        }
        if (shown.isEmpty()) {
            EmptyScreen(
                stringRes = if (query.isNullOrBlank()) {
                    MR.strings.information_empty_library
                } else {
                    MR.strings.no_results_found
                },
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }
        val groups = remember(shown) { shown.groupBy { it.favoriteAt?.toLocalDate() }.toList() }
        FastScrollLazyColumn(contentPadding = contentPadding) {
            groups.forEach { (date, entries) ->
                item(key = "header-$date") {
                    ListGroupHeader(text = relativeDateText(date))
                }
                itemsIndexed(entries, key = { _, it -> it.id }) { index, manga ->
                    NewlyAddedItem(
                        manga = manga,
                        modifier = Modifier.mangoCard(first = index == 0, last = index == entries.lastIndex),
                        selected = manga.id in selection,
                        onClick = { if (selecting) toggle(manga) else navigator.push(MangaRoute(manga.id)) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            toggle(manga)
                        },
                        onClickDelete = { toDelete = listOf(manga) },
                    )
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
    val context = LocalContext.current
    val locale = LocalLocale.current
    val is24HourSystem = rememberIs24HourSystem()
    val timeFormat by remember { context.appGraph.uiPreferences.timeFormat }.collectAsState()
    val timeFormatter = remember(timeFormat, locale, is24HourSystem) {
        UiPreferences.timeFormat(timeFormat, locale.platformLocale, is24HourSystem)
    }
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
            shape = RowCoverShape,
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
            manga.favoriteAt?.let { addedAt ->
                Text(
                    text = addedAt.toTimestampString(timeFormatter),
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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

/** Same steps as removing from the Library. */
private fun CoroutineScope.removeMangas(
    graph: AppGraph,
    mangas: List<Manga>,
    fromLibrary: Boolean,
    downloads: Boolean,
) = launch {
    withContext(NonCancellable) {
        if (fromLibrary) {
            graph.updateManga.awaitAll(
                mangas.map {
                    it.removeCovers(graph.coverCache)
                    MangaUpdate(it.id) {
                        favoriteAt = null
                    }
                },
            )
        }
        if (downloads) {
            mangas.forEach { manga ->
                val source = graph.sourceManager.get(manga.source) as? HttpSource ?: return@forEach
                graph.downloadManager.deleteManga(manga, source)
            }
        }
    }
}
