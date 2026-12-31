package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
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

// Mango -->
/**
 * Old UI only: rounds the top of a card list while rows are scrolled under the bar above it. It is drawn by the
 * list itself, so it moves with the page during a tab swipe.
 *
 * @param top where the visible part of the list starts (below the bar and any fixed header)
 */
@Composable
fun Modifier.roundedCardViewport(state: LazyListState, top: Dp): Modifier {
    if (!LocalOldUi.current) return this
    val color = MaterialTheme.colorScheme.surface
    val distance = rememberScrollFadeDistance()
    return drawWithContent {
        drawContent()
        val progress = if (state.firstVisibleItemIndex > 0) {
            1f
        } else {
            (state.firstVisibleItemScrollOffset / distance).coerceIn(0f, 1f)
        }
        // Same outer radius and side margin as the cards
        val r = 24.dp.toPx() * progress
        if (r <= 0.5f) return@drawWithContent
        val y = top.toPx()
        val start = 12.dp.toPx()
        val end = size.width - start
        val corners = Path().apply {
            moveTo(start, y)
            lineTo(start + r, y)
            arcTo(Rect(start, y, start + 2 * r, y + 2 * r), 270f, -90f, false)
            close()
            moveTo(end, y)
            lineTo(end, y + r)
            arcTo(Rect(end - 2 * r, y, end, y + 2 * r), 0f, -90f, false)
            close()
        }
        drawPath(corners, color)
    }
}
// Mango <--
