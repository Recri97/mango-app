package eu.kanade.tachiyomi.ui.recents

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.LocalRecentsTitle
import eu.kanade.presentation.components.LocalRecentsToolbarModifier
import eu.kanade.presentation.components.RecentsFloatingTabs
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.cardItemModifier
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.util.animateItemFastScroll
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.util.lang.toTimestampString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import tachiyomi.domain.manga.interactor.GetFavorites
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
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

    Scaffold(
        topBar = { scrollBehavior ->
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
                scrollBehavior = scrollBehavior,
                standaloneSearch = true,
            )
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
                                    NewlyAddedItem(
                                        manga = manga,
                                        onClick = { navigator.push(MangaScreen(manga.id)) },
                                        modifier = Modifier.animateItemFastScroll().then(
                                            cardItemModifier(first = index == 0, last = index == entries.lastIndex),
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

@Composable
private fun NewlyAddedItem(
    manga: Manga,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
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
                .padding(start = MaterialTheme.padding.medium),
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
    }
}

private class NewlyAddedScreenModel(
    getFavorites: GetFavorites = Injekt.get(),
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
}
// Mango <--
