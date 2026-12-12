package eu.kanade.presentation.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.i18n.stringResource

// Mango -->
/** Text of the floating read button: two lines like "Continue reading" / "Chapter 1", or just "Start". */
@Composable
fun MangaReadFabText(
    isReading: Boolean,
    nextChapterName: String?,
) {
    if (isReading && nextChapterName != null) {
        Column {
            Text(
                text = stringResource(KMR.strings.action_continue_reading),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            Text(
                text = nextChapterName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Text(text = stringResource(MR.strings.action_start))
    }
}
// Mango <--
