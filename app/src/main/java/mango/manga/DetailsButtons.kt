package mango.manga

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.manga.MangaScreenItem
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FilterList
import mihon.icons.materialsymbols.rounded.KeyboardArrowUp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The buttons above the read button of the details: filter, shown once the chapter header went under the title bar,
 * and scroll to top, shown once the title scrolled out of the screen.
 *
 * @param topBarHeight height of the title bar in pixels
 */
@Composable
fun DetailsButtons(
    listState: LazyListState,
    topBarHeight: () -> Int,
    filterActive: Boolean,
    selecting: Boolean,
    onClickFilter: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val showScrollUp by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val headerGone by remember { derivedStateOf { listState.isChapterHeaderScrolledOff(topBarHeight()) } }
    val colors = MaterialTheme.colorScheme

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailsButton(
            visible = headerGone && !selecting,
            icon = MaterialSymbols.Rounded.FilterList,
            contentDescription = stringResource(MR.strings.action_filter),
            // Same highlight meaning as the header: a filter is active
            containerColor = if (filterActive) colors.primary else colors.secondaryContainer,
            contentColor = if (filterActive) colors.onPrimary else colors.onSecondaryContainer,
            onClick = onClickFilter,
        )
        DetailsButton(
            visible = showScrollUp && !selecting,
            icon = MaterialSymbols.Rounded.KeyboardArrowUp,
            contentDescription = null,
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
        )
    }
}

/** True once the chapter header went up behind the title bar. False while it is visible or still below. */
private fun LazyListState.isChapterHeaderScrolledOff(topBarHeight: Int): Boolean {
    val info = layoutInfo
    val items = info.visibleItemsInfo
    val header = items.firstOrNull { it.contentType == MangaScreenItem.CHAPTER_HEADER }
    // Measured from the top of the list, whether or not it has a top content padding
    if (header != null) return header.offset + header.size - info.viewportStartOffset <= topBarHeight
    // Header not composed: it is above only if chapter rows are on the screen
    return items.any { it.contentType == MangaScreenItem.CHAPTER }
}

@Composable
private fun DetailsButton(
    visible: Boolean,
    icon: ImageVector,
    contentDescription: String?,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    // Fade only: with a scale animation the button could be drawn but not receive touches
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        // Less rounded while held
        val corner by animateDpAsState(
            targetValue = if (pressed) 6.dp else 14.dp,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
            label = "detailsButtonCorner",
        )
        SmallFloatingActionButton(
            onClick = onClick,
            interactionSource = source,
            shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
            containerColor = containerColor,
            contentColor = contentColor,
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}
