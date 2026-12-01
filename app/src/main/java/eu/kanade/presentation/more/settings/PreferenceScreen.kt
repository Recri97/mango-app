package eu.kanade.presentation.more.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import eu.kanade.presentation.components.cardContainerColor
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.presentation.more.settings.widget.PreferenceGroupHeader
import kotlinx.coroutines.delay
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import kotlin.time.Duration.Companion.seconds

/**
 * Preference Screen composable which contains a list of [Preference] items
 * @param items [Preference] items which should be displayed on the preference screen. An item can be a single [PreferenceItem] or a group ([Preference.PreferenceGroup])
 * @param modifier [Modifier] to be applied to the preferenceScreen layout
 */
@Composable
fun PreferenceScreen(
    items: List<Preference>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    // KMK -->
    state: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
    // KMK <--
) {
    val highlightKey = SearchableSettings.highlightKey
    if (highlightKey != null) {
        LaunchedEffect(Unit) {
            val i = items.findHighlightedIndex(highlightKey)
            if (i >= 0) {
                delay(0.5.seconds)
                // KMK -->
                state.animateScrollToItem(if (header != null) i + 1 else i)
                // KMK <--
            }
            SearchableSettings.highlightKey = null
        }
    }

    ScrollbarLazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
    ) {
        // KMK -->
        if (header != null) {
            item(key = "settings-large-title") { header() }
        }
        // KMK <--
        items.fastForEachIndexed { i, preference ->
            when (preference) {
                // Create Preference Group
                is Preference.PreferenceGroup -> {
                    if (!preference.enabled) return@fastForEachIndexed

                    item {
                        Column {
                            PreferenceGroupHeader(title = preference.title)
                        }
                    }
                    // KMK -->
                    val enabledItems = preference.preferenceItems.filter { it.enabled }
                    items(preference.preferenceItems) { item ->
                        val pos = enabledItems.indexOf(item)
                        val prev = enabledItems.getOrNull(pos - 1)
                        val next = enabledItems.getOrNull(pos + 1)
                        PreferenceCard(
                            first = pos <= 0 || prev is Preference.PreferenceItem.InfoPreference,
                            last = pos < 0 || next == null || next is Preference.PreferenceItem.InfoPreference,
                            visible = item.enabled,
                            card = item !is Preference.PreferenceItem.InfoPreference,
                        ) {
                            PreferenceItem(
                                item = item,
                                highlightKey = highlightKey,
                            )
                        }
                    }
                    // KMK <--
                    item {
                        if (i < items.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                // Create Preference Item
                is Preference.PreferenceItem<*, *> -> item {
                    // KMK -->
                    // Consecutive top-level items share one card group.
                    val prev = items.subList(0, i).lastOrNull { it.isShown() }
                    val next = items.subList(i + 1, items.size).firstOrNull { it.isShown() }
                    PreferenceCard(
                        first = prev !is Preference.PreferenceItem<*, *> || prev is Preference.PreferenceItem.InfoPreference,
                        last = next !is Preference.PreferenceItem<*, *> || next is Preference.PreferenceItem.InfoPreference,
                        visible = preference.enabled,
                        card = preference !is Preference.PreferenceItem.InfoPreference,
                    ) {
                        PreferenceItem(
                            item = preference,
                            highlightKey = highlightKey,
                        )
                    }
                    // KMK <--
                }
            }
        }
    }
}

private fun List<Preference>.findHighlightedIndex(highlightKey: String): Int {
    return flatMap {
        if (it is Preference.PreferenceGroup) {
            buildList<String?> {
                add(null) // Header
                addAll(it.preferenceItems.map { groupItem -> groupItem.title })
                add(null) // Spacer
            }
        } else {
            listOf(it.title)
        }
    }.indexOfFirst { it == highlightKey }
}

// KMK -->
private fun Preference.isShown(): Boolean = when (this) {
    is Preference.PreferenceGroup -> enabled
    is Preference.PreferenceItem<*, *> -> enabled
}

@Composable
private fun PreferenceCard(
    first: Boolean,
    last: Boolean,
    visible: Boolean,
    card: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!card) {
        content()
        return
    }
    val big = 28.dp
    val small = 6.dp
    Box(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = if (visible && !last) 2.dp else 0.dp)
            .clip(
                RoundedCornerShape(
                    topStart = if (first) big else small,
                    topEnd = if (first) big else small,
                    bottomStart = if (last) big else small,
                    bottomEnd = if (last) big else small,
                ),
            )
            .background(cardContainerColor()),
    ) {
        content()
    }
}
// KMK <--
