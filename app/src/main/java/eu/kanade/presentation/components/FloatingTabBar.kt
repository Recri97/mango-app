package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt

data class FloatingTabItem(
    val title: String,
    val badge: Int? = null,
    val icon: ImageVector? = null,
)

private val InnerCorner = 10.dp
private val EdgeFade = 28.dp

/**
 * Row of separate chips (Material 3 Expressive style): the selected chip is a full pill, the others
 * are rounded rectangles whose outer ends stay round. There is no container behind the chips.
 *
 * @param fixedWidth false: the chips are as wide as their text and the row scrolls sideways when it
 * does not fit, with a fade on the edge that has more chips behind it.
 * true: the chips share the full width equally.
 * @param chipHeight height of one chip.
 * @param minChipWidth smallest width of a chip (when it is not fixedWidth).
 * @param badgeBackground true: the count sits on its own rounded background.
 * @param selectionPosition live position of the selection (page + swipe fraction). When given,
 * the chip shapes and colours follow it while the user swipes, instead of switching afterwards.
 */
@Composable
fun FloatingTabBar(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fixedWidth: Boolean = false,
    chipHeight: Dp = 44.dp,
    minChipWidth: Dp = 0.dp,
    badgeBackground: Boolean = false,
    selectionPosition: (() -> Float)? = null,
) {
    val colors = MaterialTheme.colorScheme
    // Mango: colours from LibraryM3E.kt
    val selectedColor = colors.primary
    val scrollState = rememberScrollState()
    // Bounds of every chip inside the (scrolling) row
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var viewportWidth by remember { mutableIntStateOf(0) }

    if (!fixedWidth) {
        LaunchedEffect(selectedIndex, bounds[selectedIndex], viewportWidth) {
            val rect = bounds[selectedIndex] ?: return@LaunchedEffect
            val target = (rect.center.x - viewportWidth / 2f).roundToInt().coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(target)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (fixedWidth) {
                    Modifier
                } else {
                    // Mango: fade on both edges, from LibraryM3E.kt (horizontalFade)
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val f = (EdgeFade.toPx().coerceAtMost(size.width / 2)) / size.width
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    f to Color.Black,
                                    1f - f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { viewportWidth = it.width }
                .then(if (fixedWidth) Modifier else Modifier.horizontalScroll(scrollState))
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                // Mango: one composable per chip. While swiping, only the two chips next to the finger
                // recompose; before, the whole row recomposed on every frame and made the swipe lag.
                FloatingChip(
                    item = item,
                    index = index,
                    lastIndex = items.lastIndex,
                    selected = index == selectedIndex,
                    fixedWidth = fixedWidth,
                    chipHeight = chipHeight,
                    minChipWidth = minChipWidth,
                    badgeBackground = badgeBackground,
                    selectionPosition = selectionPosition,
                    onClick = { onTabClick(index) },
                    onBounds = { rect -> if (bounds[index] != rect) bounds[index] = rect },
                    modifier = if (fixedWidth) Modifier.weight(1f) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun FloatingChip(
    item: FloatingTabItem,
    index: Int,
    lastIndex: Int,
    selected: Boolean,
    fixedWidth: Boolean,
    chipHeight: Dp,
    minChipWidth: Dp,
    badgeBackground: Boolean,
    selectionPosition: (() -> Float)?,
    onClick: () -> Unit,
    onBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val selectedColor = colors.primary
    val fullRadius = chipHeight / 2
    val idleColor = colors.surfaceContainerHighest
    val idleContent = colors.onSurface
    val animatedStart by animateDpAsState(
        targetValue = if (selected || index == 0) fullRadius else InnerCorner,
        animationSpec = tween(250),
        label = "chipStartRadius",
    )
    val animatedEnd by animateDpAsState(
        targetValue = if (selected || index == lastIndex) fullRadius else InnerCorner,
        animationSpec = tween(250),
        label = "chipEndRadius",
    )
    val animatedBackground by animateColorAsState(
        targetValue = if (selected) selectedColor else idleColor,
        label = "chipBackground",
    )
    val animatedContent by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else idleContent,
        label = "chipContent",
    )
    // 0..1: how much this chip is "the selected one" right now (follows the finger).
    // derivedStateOf: chips further than one page away keep 0 and are not recomposed at all.
    val liveState = remember(selectionPosition, index) {
        selectionPosition?.let { position ->
            derivedStateOf { (1f - abs(position() - index)).coerceIn(0f, 1f) }
        }
    }
    // Mango: text colour changes once, when the selected page changes. The shape and colour of the background
    // follow the finger in the DRAW phase (like the sliding pill of v1.15.9): no recomposition, no relayout.
    val content = animatedContent
    val backgroundModifier = if (liveState != null) {
        Modifier
            .clip(RoundedCornerShape(fullRadius)) // only for the ripple
            .drawBehind {
                val live = liveState.value
                val full = size.height / 2f
                val inner = InnerCorner.toPx()
                val startR = lerp(if (index == 0) full else inner, full, live)
                val endR = lerp(if (index == lastIndex) full else inner, full, live)
                val color = lerp(idleColor, selectedColor, live)
                if (startR == endR) {
                    drawRoundRect(color, cornerRadius = CornerRadius(startR))
                } else {
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(0f, 0f, size.width, size.height),
                                topLeft = CornerRadius(startR),
                                topRight = CornerRadius(endR),
                                bottomRight = CornerRadius(endR),
                                bottomLeft = CornerRadius(startR),
                            ),
                        )
                    }
                    drawPath(path, color)
                }
            }
    } else {
        Modifier
            .clip(
                RoundedCornerShape(
                    topStart = animatedStart,
                    topEnd = animatedEnd,
                    bottomEnd = animatedEnd,
                    bottomStart = animatedStart,
                ),
            )
            .background(animatedBackground)
    }

    Box(
        modifier = modifier
            .height(chipHeight)
            .widthIn(min = minChipWidth)
            .onGloballyPositioned {
                val position = it.positionInParent()
                onBounds(
                    Rect(
                        left = position.x,
                        top = position.y,
                        right = position.x + it.size.width,
                        bottom = position.y + it.size.height,
                    ),
                )
            }
            .then(backgroundModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                item.icon?.let {
                    Icon(imageVector = it, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = item.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    // Equal-width chips: the title gives way, so the count is never squeezed to nothing
                    modifier = if (fixedWidth) Modifier.weight(1f, fill = false) else Modifier,
                )
                item.badge?.let {
                    Spacer(Modifier.width(8.dp))
                    if (badgeBackground) {
                        TabBadge(count = it, selected = selected)
                    } else {
                        Text(
                            text = "$it",
                            maxLines = 1,
                            softWrap = false,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/** Count on its own rounded background (LibraryM3E.kt): inverted on the selected chip. */
@Composable
private fun TabBadge(count: Int, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.secondaryContainer,
        label = "tabBadgeBackground",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSecondaryContainer,
        label = "tabBadgeContent",
    )
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 22.dp)
            .height(20.dp)
            .background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$count",
            color = content,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
