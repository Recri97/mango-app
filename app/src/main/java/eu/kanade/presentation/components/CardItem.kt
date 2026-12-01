package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/** Rounded grouped-card background for list rows (28dp outer, 6dp inner corners). */
@Composable
fun cardItemModifier(first: Boolean, last: Boolean): Modifier {
    val big = 28.dp
    val small = 6.dp
    return Modifier
        .padding(horizontal = 12.dp)
        .padding(bottom = if (last) 0.dp else 2.dp)
        .clip(
            RoundedCornerShape(
                topStart = if (first) big else small,
                topEnd = if (first) big else small,
                bottomStart = if (last) big else small,
                bottomEnd = if (last) big else small,
            ),
        )
        .background(cardContainerColor())
}
