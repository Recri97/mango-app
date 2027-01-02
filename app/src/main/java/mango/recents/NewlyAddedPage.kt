package mango.recents

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.lang.toLocalDate
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen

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

    Scaffold(
        topBar = { scrollBehavior ->
            RecentsTopBar(scrollBehavior) { recentsTitle ->
                SearchToolbar(
                    titleContent = {
                        AppBarTitle(recentsTitle ?: stringResource(MR.strings.label_newly_added))
                    },
                    searchQuery = query,
                    onChangeSearchQuery = { query = it },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { contentPadding ->
        val all = library
        if (all == null) {
            LoadingScreen(Modifier.padding(contentPadding))
            return@Scaffold
        }
        val shown = remember(all, query) {
            val text = query?.trim().orEmpty()
            if (text.isEmpty()) all else all.filter { it.title.contains(text, ignoreCase = true) }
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
                items(entries, key = { it.id }) { manga ->
                    NewlyAddedItem(manga = manga, onClick = { navigator.push(MangaRoute(manga.id)) })
                }
            }
        }
    }
}

@Composable
private fun NewlyAddedItem(manga: Manga, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .height(96.dp)
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Book(
            modifier = Modifier.fillMaxHeight(),
            data = remember(manga) { manga.asMangaCover() },
        )
        Column(modifier = Modifier.weight(1f).padding(start = MaterialTheme.padding.medium)) {
            Text(
                text = manga.title,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
