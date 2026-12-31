package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.observePress
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

data class FloatingTabItem(
    val title: String,
    val badge: Int? = null,
    val icon: ImageVector? = null,
    // Mango: relative width of the chip when fixedWidth (1 = equal share)
    val weight: Float = 1f,
)

private val InnerCorner = 10.dp
private val PressedCorner = 4.dp // Mango: corner while the chip is held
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
    chipHeight: Dp = 35.dp, // Mango
    minChipWidth: Dp = 0.dp,
    badgeBackground: Boolean = false,
    selectionPosition: (() -> Float)? = null,
    // Mango: several chips can be selected at once (global search filters); selectedIndex is then ignored
    selectedIndices: Set<Int>? = null,
) {
    // Mango -->
    if (LocalOldUi.current) {
        KomikkuTabBar(items, selectedIndex, onTabClick, modifier, fixedWidth, selectedIndices)
        return
    }
    // Mango <--
    val colors = MaterialTheme.colorScheme
    val selectedColor = colors.primary
    val idleColor = colors.surfaceContainerHighest
    val fadeColor = colors.background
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
                    // Mango: edge fade drawn as a plain overlay (no offscreen layer, so it is cheap) and
                    // only on the side that still has chips behind it. Read in the draw phase only.
                    Modifier.drawWithContent {
                        drawContent()
                        val fade = EdgeFade.toPx()
                        val left = (scrollState.value / fade).coerceIn(0f, 1f)
                        val right = ((scrollState.maxValue - scrollState.value) / fade).coerceIn(0f, 1f)
                        if (left > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to fadeColor.copy(alpha = left),
                                    1f to Color.Transparent,
                                    endX = fade,
                                ),
                                size = Size(fade, size.height),
                            )
                        }
                        if (right > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    1f to fadeColor.copy(alpha = right),
                                    startX = size.width - fade,
                                    endX = size.width,
                                ),
                                topLeft = Offset(size.width - fade, 0f),
                                size = Size(fade, size.height),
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
                val selected = if (selectedIndices != null) index in selectedIndices else index == selectedIndex
                val content by animateColorAsState(
                    targetValue = if (selected) colors.onPrimary else colors.onSurface,
                    label = "chipContent",
                )
                // Used when there is no live swipe position (Browse, Recents)
                val tapProgress = animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = tween(250),
                    label = "chipSelection",
                )
                val isFirst = index == 0
                val isLast = index == items.lastIndex
                // Mango: while held the chip gets less rounded
                val pressSource = remember { MutableInteractionSource() }
                val sourcePressed by pressSource.collectIsPressedAsState()
                // Finger down is seen at once (a clickable inside a scrolling row only reports the press after a delay)
                var touching by remember { mutableStateOf(false) }
                val pressed = sourcePressed || touching
                val pressProgressValue = tachiyomi.presentation.core.components.rememberPressProgress(pressed)
                Box(
                    modifier = Modifier
                        .then(if (fixedWidth) Modifier.weight(item.weight) else Modifier)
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
                        // Mango: shape and colour are drawn here, in the draw phase, so following the
                        // finger while swiping does not recompose the chips on every frame.
                        .drawBehind {
                            val p = if (selectionPosition != null) {
                                (1f - abs(selectionPosition() - index)).coerceIn(0f, 1f)
                            } else {
                                tapProgress.value
                            }
                            val chipShape = ChipShape(
                                isFirst = isFirst,
                                isLast = isLast,
                                p = p,
                                press = pressProgressValue,
                                innerPx = InnerCorner.toPx(),
                                pressedPx = PressedCorner.toPx(),
                            )
                            drawOutline(
                                outline = chipShape.createOutline(size, layoutDirection, this),
                                color = lerp(idleColor, selectedColor, p),
                            )
                        }
                        // Clip only the ripple (after the background was drawn, so the shape is not cut)
                        .graphicsLayer {
                            val p = if (selectionPosition != null) {
                                (1f - abs(selectionPosition() - index)).coerceIn(0f, 1f)
                            } else {
                                tapProgress.value
                            }
                            // The ripple / pressed tint follows the same morphing shape as the chip
                            shape = ChipShape(
                                isFirst = isFirst,
                                isLast = isLast,
                                p = p,
                                press = pressProgressValue,
                                innerPx = InnerCorner.toPx(),
                                pressedPx = PressedCorner.toPx(),
                            )
                            clip = true
                        }
                        .observePress { touching = it }
                        .clickable(
                            interactionSource = pressSource,
                            indication = LocalIndication.current,
                        ) { onTabClick(index) }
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
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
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
        }
    }
}

// Mango -->
/**
 * The same bar with the look of Komikku ("Use old UI" off): a tab row for pages and categories, filter chips
 * for the source and search filters (the ones with icons, or where several can be on).
 */
@Composable
private fun KomikkuTabBar(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier,
    fixedWidth: Boolean,
    selectedIndices: Set<Int>?,
) {
    if (items.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedIndices != null || items.any { it.icon != null }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = MaterialTheme.padding.small),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                items.forEachIndexed { index, item ->
                    FilterChip(
                        selected = selectedIndices?.contains(index) ?: (index == selectedIndex),
                        onClick = { onTabClick(index) },
                        leadingIcon = item.icon?.let { icon ->
                            {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        },
                        label = { Text(text = item.title) },
                    )
                }
            }
            HorizontalDivider()
        } else {
            val current = selectedIndex.coerceIn(0, items.lastIndex)
            val tabs: @Composable () -> Unit = {
                items.forEachIndexed { index, item ->
                    Tab(
                        selected = current == index,
                        onClick = { onTabClick(index) },
                        text = { TabText(text = item.title, badgeCount = item.badge) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (fixedWidth) {
                PrimaryTabRow(selectedTabIndex = current) { tabs() }
            } else {
                PrimaryScrollableTabRow(selectedTabIndex = current, edgePadding = 0.dp, divider = {}) { tabs() }
                HorizontalDivider()
            }
        }
    }
}
// Mango <--

/** Count on its own pill-shaped background (as in v1.15.9): inverted on the selected chip. */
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
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
        )
    }
}

// Mango -->
/**
 * Shape of a chip of the floating tab bar: [p] 0..1 is how selected it is (towards a pill), [press] 0..1 how far it is
 * pressed (less rounded, only on the side facing the neighbour for the first / last chip).
 */
private class ChipShape(
    private val isFirst: Boolean,
    private val isLast: Boolean,
    private val p: Float,
    private val press: Float,
    private val innerPx: Float,
    private val pressedPx: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val full = size.height / 2f
        val pressedCorner = pressedPx.coerceAtMost(full)
        val start0 = (if (isFirst) full else innerPx) + (full - (if (isFirst) full else innerPx)) * p
        val end0 = (if (isLast) full else innerPx) + (full - (if (isLast) full else innerPx)) * p
        val lessStart = minOf(start0, pressedCorner)
        val lessEnd = minOf(end0, pressedCorner)
        val targetStart = if (isFirst && !isLast) start0 else lessStart
        val targetEnd = if (isLast && !isFirst) end0 else lessEnd
        val start = (start0 + (targetStart - start0) * press).coerceIn(0f, full)
        val end = (end0 + (targetEnd - end0) * press).coerceIn(0f, full)
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(start),
                topRightCornerRadius = CornerRadius(end),
                bottomRightCornerRadius = CornerRadius(end),
                bottomLeftCornerRadius = CornerRadius(start),
            ),
        )
    }
}
// Mango <--
