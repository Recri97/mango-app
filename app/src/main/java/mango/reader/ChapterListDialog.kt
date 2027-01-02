package mango.reader

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter

/** The chapters the reader can move through, opened from the dock. */
@Composable
fun ChapterListDialog(
    chapters: List<ReaderChapter>,
    currentChapter: ReaderChapter?,
    onDismissRequest: () -> Unit,
    onClickChapter: (ReaderChapter) -> Unit,
) {
    // Opens with the current chapter in view, one row below the top
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (chapters.indexOf(currentChapter) - 1).coerceAtLeast(0),
    )
    AdaptiveSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(
            state = listState,
            modifier = Modifier.heightIn(min = 200.dp, max = 500.dp), // a half sheet, not full screen
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            items(chapters, key = { it.chapter.id }) { item ->
                val chapter = item.chapter
                val isCurrent = item == currentChapter
                val color = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    chapter.read -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClickChapter(item) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = chapter.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else null,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val date = chapter.dateUpload?.let { relativeDateText(it) }
                    val details = listOfNotNull(date, chapter.scanlator?.takeIf { it.isNotBlank() })
                    if (details.isNotEmpty()) {
                        Text(
                            text = details.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
