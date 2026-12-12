package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

// Same flight animation as the floating navigation bar, kept here so the two do not depend on each other
private val SmoothLiquidEasing = CubicBezierEasing(0.32f, 0f, 0.14f, 1f)
private const val TAP_MIN_DURATION_MS = 350
private const val TAP_MAX_DURATION_MS = 400
private const val TAP_PER_TILE_MS = 16f

data class FloatingTabItem(
    val title: String,
    val badge: Int? = null,
    val icon: ImageVector? = null,
)

/**
 * Tab row in the style of the floating navigation bar: a rounded bar and a pill that glides to the
 * selected tab (same flight animation as the nav bar). No stroke, and the labels are always shown.
 *
 * @param fixedWidth false: the bar is as wide as its tabs (centred, scrolls when it does not fit).
 * true: the bar fills the width and the tabs share it equally.
 */
@Composable
fun FloatingTabBar(
    items: List<FloatingTabItem>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fixedWidth: Boolean = false,
    // Mango: slot to glide from when the bar is created (null = start on the selected tab)
    animateFrom: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    val pillColor = colors.primaryContainer
    val scrollState = rememberScrollState()
    // Bounds of every tab inside the (scrolling) row
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var viewportWidth by remember { mutableIntStateOf(0) }

    // Same flight as FloatingNavBar: the pill glides between slots over 350-400ms.
    val flight = remember { Animatable(1f) }
    val initialSlot = (animateFrom ?: selectedIndex).coerceAtLeast(0).toFloat()
    var startSlot by remember { mutableFloatStateOf(initialSlot) }
    var targetSlot by remember { mutableFloatStateOf(initialSlot) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex < 0) return@LaunchedEffect
        val current = startSlot + (targetSlot - startSlot) * flight.value
        if (abs(current - selectedIndex) <= 0.001f) {
            startSlot = selectedIndex.toFloat()
            targetSlot = selectedIndex.toFloat()
            flight.snapTo(1f)
            return@LaunchedEffect
        }
        val dist = abs(selectedIndex - current)
        val duration = (TAP_MIN_DURATION_MS + (dist - 1f).coerceAtLeast(0f) * TAP_PER_TILE_MS)
            .roundToInt()
            .coerceIn(TAP_MIN_DURATION_MS, TAP_MAX_DURATION_MS)
        startSlot = current
        targetSlot = selectedIndex.toFloat()
        flight.snapTo(0f)
        flight.animateTo(1f, tween(duration, easing = SmoothLiquidEasing))
    }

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
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (fixedWidth) Modifier.fillMaxWidth() else Modifier)
                .clip(CircleShape)
                // Same colour as the reader's floating tool and the nav bar
                .background(toolbarButtonColor(), CircleShape)
                .floatingBorder(CircleShape)
                .onSizeChanged { viewportWidth = it.width }
                .then(if (fixedWidth) Modifier else Modifier.horizontalScroll(scrollState))
                .padding(5.dp)
                .drawBehind {
                    val count = items.size
                    // selectedIndex < 0: nothing is selected, no pill
                    if (selectedIndex < 0 || count == 0 || bounds.isEmpty()) return@drawBehind
                    val slot = (startSlot + (targetSlot - startSlot) * flight.value)
                        .coerceIn(0f, (count - 1).toFloat())
                    val lo = slot.toInt().coerceIn(0, count - 1)
                    val hi = (lo + 1).coerceAtMost(count - 1)
                    val frac = slot - lo
                    val r0 = bounds[lo] ?: return@drawBehind
                    val r1 = bounds[hi] ?: return@drawBehind
                    val eased = frac * frac * (3f - 2f * frac)
                    val centerX = r0.center.x + (r1.center.x - r0.center.x) * frac
                    val width = r0.width + (r1.width - r0.width) * eased
                    val top = r0.top + (r1.top - r0.top) * eased
                    val height = r0.height + (r1.height - r0.height) * eased
                    // Mango: with 2-3 tabs the pill is a capsule end on the outer tabs (flatter inner
                    // side) and a small rounded square in the middle, morphing as it glides
                    val full = height / 2f
                    val small = 6.dp.toPx().coerceAtMost(full)
                    fun radii(i: Int): Pair<Float, Float> = when {
                        count !in 2..3 -> full to full
                        i == 0 -> full to small
                        i == count - 1 -> small to full
                        else -> small to small
                    }
                    val (l0, rr0) = radii(lo)
                    val (l1, rr1) = radii(hi)
                    val leftR = l0 + (l1 - l0) * eased
                    val rightR = rr0 + (rr1 - rr0) * eased
                    val rect = Rect(centerX - width / 2f, top, centerX + width / 2f, top + height)
                    drawPath(
                        Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = rect,
                                    topLeft = CornerRadius(leftR),
                                    topRight = CornerRadius(rightR),
                                    bottomRight = CornerRadius(rightR),
                                    bottomLeft = CornerRadius(leftR),
                                ),
                            )
                        },
                        color = pillColor,
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val content by animateColorAsState(
                    targetValue = if (selected) colors.onPrimaryContainer else toolbarButtonContentColor(),
                    label = "floatingTabContent",
                )
                Box(
                    modifier = Modifier
                        .then(if (fixedWidth) Modifier.weight(1f) else Modifier)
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
                        .clip(CircleShape)
                        .clickable { onTabClick(index) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalContentColor provides content) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            item.icon?.let {
                                Icon(imageVector = it, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = item.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                // Equal-width tabs: the title gives way, so the count badge is never squeezed to nothing
                                modifier = if (fixedWidth) Modifier.weight(1f, fill = false) else Modifier,
                            )
                            item.badge?.let {
                                Spacer(Modifier.width(6.dp))
                                TabBadge(count = it, selected = selected)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Count next to a tab name. On the selected tab it is inverted (solid content colour on the pill
 * colour) so the number stays easy to read; on the other tabs it sits on a slightly lighter chip.
 */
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
