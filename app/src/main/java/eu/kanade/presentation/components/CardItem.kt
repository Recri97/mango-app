package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/** Rounded grouped-card background for list rows (24dp outer, 4dp inner corners, as in ShotenSauce). */
@Composable
fun cardItemModifier(
    first: Boolean,
    last: Boolean,
    // Rows that continue the same card as the row above / below (no gap, square joint corners)
    joinedTop: Boolean = false,
    joinedBottom: Boolean = false,
    color: androidx.compose.ui.graphics.Color = cardContainerColor(),
    // Side margin of the card (12dp by default, same as Settings)
    horizontalMargin: androidx.compose.ui.unit.Dp = 12.dp,
): Modifier {
    val big = 24.dp
    val small = 4.dp
    return Modifier
        .padding(horizontal = horizontalMargin)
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
