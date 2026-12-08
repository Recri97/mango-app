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
fun cardItemModifier(
    first: Boolean,
    last: Boolean,
    // Rows that continue the same card as the row above / below (no gap, square joint corners)
    joinedTop: Boolean = false,
    joinedBottom: Boolean = false,
    color: androidx.compose.ui.graphics.Color = cardContainerColor(),
): Modifier {
    val big = 28.dp
    val small = 6.dp
    return Modifier
        .padding(horizontal = 12.dp)
        .padding(bottom = if (last || joinedBottom) 0.dp else 2.dp)
        .clip(
            RoundedCornerShape(
                topStart = if (joinedTop) 0.dp else if (first) big else small,
                topEnd = if (joinedTop) 0.dp else if (first) big else small,
                bottomStart = if (joinedBottom) 0.dp else if (last) big else small,
                bottomEnd = if (joinedBottom) 0.dp else if (last) big else small,
            ),
        )
        .background(color)
}
