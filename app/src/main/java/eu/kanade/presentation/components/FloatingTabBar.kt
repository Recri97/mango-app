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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

data class FloatingTabItem(
    val title: String,
    val badge: Int? = null,
    val icon: ImageVector? = null,
)

private val InnerCorner = 8.dp
private val EdgeFade = 36.dp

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
    val selectedColor = colors.primaryContainer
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
                    // Fade out the chips on the side that can still be scrolled
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val fade = EdgeFade.toPx()
                            if (scrollState.canScrollBackward) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, Color.Black),
                                        startX = 0f,
                                        endX = fade,
                                    ),
                                    size = Size(fade, size.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (scrollState.canScrollForward) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startX = size.width - fade,
                                        endX = size.width,
                                    ),
                                    topLeft = Offset(size.width - fade, 0f),
                                    size = Size(fade, size.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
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
                val selected = index == selectedIndex
                val fullRadius = chipHeight / 2
                val idleColor = toolbarButtonColor()
                val idleContent = toolbarButtonContentColor()
                val animatedStart by animateDpAsState(
                    targetValue = if (selected || index == 0) fullRadius else InnerCorner,
                    animationSpec = tween(250),
                    label = "chipStartRadius",
                )
                val animatedEnd by animateDpAsState(
                    targetValue = if (selected || index == items.lastIndex) fullRadius else InnerCorner,
                    animationSpec = tween(250),
                    label = "chipEndRadius",
                )
                val animatedBackground by animateColorAsState(
                    targetValue = if (selected) selectedColor else idleColor,
                    label = "chipBackground",
                )
                val animatedContent by animateColorAsState(
                    targetValue = if (selected) colors.onPrimaryContainer else idleContent,
                    label = "chipContent",
                )
                // 0..1: how much this chip is "the selected one" right now (follows the finger)
                val live = selectionPosition?.let { (1f - abs(it() - index)).coerceIn(0f, 1f) }
                val startRadius = if (live != null) {
                    lerp(if (index == 0) fullRadius else InnerCorner, fullRadius, live)
                } else {
                    animatedStart
                }
                val endRadius = if (live != null) {
                    lerp(if (index == items.lastIndex) fullRadius else InnerCorner, fullRadius, live)
                } else {
                    animatedEnd
                }
                val background = if (live != null) lerp(idleColor, selectedColor, live) else animatedBackground
                val content = if (live != null) {
                    lerp(idleContent, colors.onPrimaryContainer, live)
                } else {
                    animatedContent
                }
                Box(
                    modifier = Modifier
                        .then(if (fixedWidth) Modifier.weight(1f) else Modifier)
                        .height(chipHeight)
                        .widthIn(min = minChipWidth)
                        .onGloballyPositioned {
                            val position = it.positionInParent()
                            val rect = Rect(
                                left = position.x,
                                top = position.y,
                                right = position.x + it.size.width,
                                bottom = position.y + it.size.height,
                            )
                            if (bounds[index] != rect) bounds[index] = rect
                        }
                        .clip(
                            RoundedCornerShape(
                                topStart = startRadius,
                                topEnd = endRadius,
                                bottomEnd = endRadius,
                                bottomStart = startRadius,
                            ),
                        )
                        .background(background)
                        .clickable { onTabClick(index) }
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
                                Spacer(Modifier.width(6.dp))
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
        }
    }
}

/** Count on its own background: inverted on the selected chip, a lighter chip on the others. */
@Composable
private fun TabBadge(count: Int, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.surfaceContainerHighest,
        label = "tabBadgeBackground",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.onSurface,
        label = "tabBadgeContent",
    )
    Surface(
        shape = CircleShape,
        color = background,
        contentColor = content,
    ) {
        Text(
            text = "$count",
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
        )
    }
}
