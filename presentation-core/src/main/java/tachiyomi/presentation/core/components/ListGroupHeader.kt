package tachiyomi.presentation.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.material.padding

@Composable
fun ListGroupHeader(
    text: String,
    modifier: Modifier = Modifier,
    // KMK -->
    tonalElevation: Dp = 0.dp,
    count: Int? = null,
    // Mango: no opaque background behind the title (floating look)
    transparent: Boolean = false,
    // KMK <--
) {
    // KMK -->
    Surface(
        modifier = modifier
            .fillMaxWidth()
            // Mango: soft gradient behind a floating title, like the scrim of Updates/History
            .then(
                if (transparent) {
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                androidx.compose.ui.graphics.Color.Transparent,
                            ),
                        ),
                    )
                } else {
                    Modifier
                },
            ),
        tonalElevation = tonalElevation,
        color = if (transparent) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // KMK <--
            Text(
                text = text,
                modifier = Modifier
                    .padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                color = MaterialTheme.colorScheme.primary, // Mango: like the mockup
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyMedium,
            )
            // KMK -->
            if (count != null) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text("$count")
                }
            }
            // KMK <--
        }
    }
}
