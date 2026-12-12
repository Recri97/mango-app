package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

// Mango -->
/**
 * When the merged Recents tab shows the Updates or History screen it provides this so their app bars
 * show the switch instead of their own title.
 */
val LocalRecentsTitle = compositionLocalOf<(@Composable () -> Unit)?> { null }

/** Two pills: Updates | History. */
@Composable
fun RecentsModeSwitch(
    showHistory: Boolean,
    onChange: (history: Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp),
    ) {
        RecentsModePill(
            text = stringResource(MR.strings.label_recent_updates),
            selected = !showHistory,
            onClick = { onChange(false) },
        )
        RecentsModePill(
            text = stringResource(MR.strings.history),
            selected = showHistory,
            onClick = { onChange(true) },
        )
    }
}

@Composable
private fun RecentsModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
// Mango <--
