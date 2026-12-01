package eu.kanade.presentation.library.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import eu.kanade.domain.base.BasePreferences
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

private val FilterChipShape = RoundedCornerShape(12.dp)

/**
 * Row of quick filter chips shown under the library tabs.
 * Uses the same preferences and tri-state toggle as the filter dialog,
 * so a chip and the dialog always show the same state.
 */
@Composable
internal fun LibraryFilterChips(
    modifier: Modifier = Modifier,
) {
    val basePreferences = remember { Injekt.get<BasePreferences>() }
    val libraryPreferences = remember { Injekt.get<LibraryPreferences>() }

    val downloadedOnly by basePreferences.downloadedOnly().collectAsState()
    val filterDownloaded by libraryPreferences.filterDownloaded().collectAsState()
    val filterUnread by libraryPreferences.filterUnread().collectAsState()
    val filterStarted by libraryPreferences.filterStarted().collectAsState()
    val filterBookmarked by libraryPreferences.filterBookmarked().collectAsState()
    val filterCompleted by libraryPreferences.filterCompleted().collectAsState()

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateFilterChip(
            label = stringResource(MR.strings.label_downloaded),
            state = if (downloadedOnly) TriState.ENABLED_IS else filterDownloaded,
            enabled = !downloadedOnly,
            onClick = { libraryPreferences.filterDownloaded().cycle() },
        )
        TriStateFilterChip(
            label = stringResource(MR.strings.action_filter_unread),
            state = filterUnread,
            onClick = { libraryPreferences.filterUnread().cycle() },
        )
        TriStateFilterChip(
            label = stringResource(MR.strings.label_started),
            state = filterStarted,
            onClick = { libraryPreferences.filterStarted().cycle() },
        )
        TriStateFilterChip(
            label = stringResource(MR.strings.action_filter_bookmarked),
            state = filterBookmarked,
            onClick = { libraryPreferences.filterBookmarked().cycle() },
        )
        TriStateFilterChip(
            label = stringResource(MR.strings.completed),
            state = filterCompleted,
            onClick = { libraryPreferences.filterCompleted().cycle() },
        )
    }
}

private fun Preference<TriState>.cycle() = getAndSet { it.next() }

/**
 * Chip for a [TriState] filter: off = outlined, "is" = filled, "not" = filled in the error color with strikethrough.
 */
@Composable
private fun TriStateFilterChip(
    label: String,
    state: TriState,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val isNot = state == TriState.ENABLED_NOT
    FilterChip(
        selected = state != TriState.DISABLED,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                text = label,
                textDecoration = if (isNot) TextDecoration.LineThrough else null,
            )
        },
        shape = FilterChipShape,
        colors = if (isNot) {
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            FilterChipDefaults.filterChipColors()
        },
    )
}
