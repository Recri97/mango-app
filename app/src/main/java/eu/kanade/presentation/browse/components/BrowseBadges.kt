package eu.kanade.presentation.browse.components

import androidx.compose.runtime.Composable
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.presentation.core.components.Badge

@Composable
internal fun InLibraryBadge(enabled: Boolean) {
    if (enabled) {
        Badge(
            imageVector = MaterialSymbols.Rounded.CollectionsBookmark,
        )
    }
}
