package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.pillShadow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One tab of the floating navigation bar.
 */
class FloatingNavEntry(
    val title: String,
    val icon: Painter,
    val badge: (@Composable () -> Unit)?,
    val selected: Boolean,
    val onClick: () -> Unit,
)

// Same easing curves as DropSauce's floating bar.
private val LabelMorphEasing = CubicBezierEasing(0.16f, 0f, 0.12f, 1f)
private val SmoothFadeInEasing = CubicBezierEasing(0.12f, 0f, 0.2f, 1f)
private val SmoothFadeOutEasing = CubicBezierEasing(0.28f, 0f, 0.6f, 1f)

private val BarShape = RoundedCornerShape(50)

// Mango: same sizes as Neiro's floating bar.
private val BarHeight = 64.dp
private val PillInset = 8.dp
private val BarMargin = 16.dp
private val BarMaxWidth = 480.dp
private val IconSize = 24.dp
private val LabelGap = 8.dp

/** Space at both sides of the selected tab's icon and label, pill inset included. */
private val SelectedSides = 48.dp

/** The narrowest an unselected tab may get before the selected one drops its label. */
private val MinTabWidth = 36.dp

// Tap flight of the pill, same timing as DropSauce's floating bar.
private val SmoothLiquidEasing = CubicBezierEasing(0.32f, 0f, 0.14f, 1f)
private const val TAP_MIN_DURATION_MS = 350
private const val TAP_MAX_DURATION_MS = 400
private const val TAP_PER_TILE_MS = 16f
private const val TAP_LABEL_SWAP_PROGRESS = 0.36f

// Label expand/shrink: 330ms like DropSauce.
private const val LabelDuration = 330

private fun smoothStep(t: Float) = t * t * (3f - 2f * t)

/**
 * Floating pill-shaped navigation bar: a rounded, outlined bar with a selection pill that glides
 * to the newly selected tab first and then grows as its label expands.
 */
@Composable
fun FloatingNavBar(
    entries: List<FloatingNavEntry>,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    // Mango: original Komikku navigation bar colours
    val pillColor = colors.secondaryContainer
    val barColor = colors.surfaceContainer

    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    val selectedIndex = entries.indexOfFirst { it.selected }
    val target = if (selectedIndex >= 0) bounds[selectedIndex] else null

    // DropSauce style tap flight: the pill glides between slots over 350-400ms; the label moves
    // to the new tab once the pill is 36% of the way there.
    val flight = remember { Animatable(1f) }
    var startSlot by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }
    var targetSlot by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }
    var labelOwner by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex < 0) return@LaunchedEffect
        val current = startSlot + (targetSlot - startSlot) * flight.value
        if (abs(current - selectedIndex) <= 0.001f) {
            startSlot = selectedIndex.toFloat()
            targetSlot = selectedIndex.toFloat()
            flight.snapTo(1f)
            labelOwner = selectedIndex
            return@LaunchedEffect
        }
        val dist = abs(selectedIndex - current)
        val duration = (TAP_MIN_DURATION_MS + (dist - 1f).coerceAtLeast(0f) * TAP_PER_TILE_MS)
            .roundToInt()
            .coerceIn(TAP_MIN_DURATION_MS, TAP_MAX_DURATION_MS)
        startSlot = current
        targetSlot = selectedIndex.toFloat()
        flight.snapTo(0f)
        flight.animateTo(1f, tween(duration, easing = SmoothLiquidEasing)) {
            if (labelOwner != selectedIndex && value >= TAP_LABEL_SWAP_PROGRESS) {
                labelOwner = selectedIndex
            }
        }
        labelOwner = selectedIndex
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            // Mango: no gradient behind the bar any more (the bar has its own shadow)
            .navigationBarsPadding()
            .padding(start = BarMargin, end = BarMargin, top = 32.dp, bottom = BarMargin),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = BarMaxWidth)
                .fillMaxWidth()
                // Swallow touches exactly on the bar, so the list behind it cannot be tapped by mistake.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                },
        ) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    // Mango: no border, a shadow instead
                    .pillShadow(BarShape)
                    .background(color = barColor, shape = BarShape),
            )
            val room = maxWidth
            val tabCount = entries.size.coerceAtLeast(1)
            val share = room / tabCount
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
            val labelWidth = entries.getOrNull(labelOwner)?.title?.let {
                with(density) { measurer.measure(it, labelStyle, maxLines = 1).size.width.toDp() }
            }
            // As in Neiro: the selected tab takes what its label needs, the others split the rest.
            val wanted = labelWidth?.let { IconSize + SelectedSides + LabelGap + it + 1.dp }
            val named = showLabels && tabCount > 1 && wanted != null && room - wanted >= MinTabWidth * (tabCount - 1)
            val selectedWidth = if (named) maxOf(wanted!!, share) else share
            val otherWidth = if (named) (room - selectedWidth) / (tabCount - 1) else share

            Row(
                modifier = Modifier
                    .height(BarHeight)
                    .drawBehind {
                        val count = entries.size
                        if (count == 0 || bounds.isEmpty()) return@drawBehind
                        val slot = (startSlot + (targetSlot - startSlot) * flight.value)
                            .coerceIn(0f, (count - 1).toFloat())
                        val lo = slot.toInt().coerceIn(0, count - 1)
                        val hi = (lo + 1).coerceAtMost(count - 1)
                        val frac = slot - lo
                        val r0 = bounds[lo] ?: return@drawBehind
                        val r1 = bounds[hi] ?: return@drawBehind
                        val eased = smoothStep(frac)
                        val centerX = r0.center.x + (r1.center.x - r0.center.x) * frac
                        val width = r0.width + (r1.width - r0.width) * eased
                        val top = r0.top + (r1.top - r0.top) * eased
                        val height = r0.height + (r1.height - r0.height) * eased
                        val inset = PillInset.toPx()
                        val pillHeight = height - inset * 2
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(centerX - width / 2f + inset, top + inset),
                            size = Size(width - inset * 2, pillHeight),
                            cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f),
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                entries.forEachIndexed { index, entry ->
                    val tabWidth by animateDpAsState(
                        targetValue = if (index == labelOwner) selectedWidth else otherWidth,
                        animationSpec = tween(durationMillis = LabelDuration, easing = LabelMorphEasing),
                        label = "navItemWidth",
                    )
                    FloatingNavItem(
                        entry = entry,
                        showLabel = named && index == labelOwner,
                        width = tabWidth,
                        modifier = Modifier.onGloballyPositioned {
                            val position = it.positionInParent()
                            val rect = Rect(
                                left = position.x,
                                top = position.y,
                                right = position.x + it.size.width,
                                bottom = position.y + it.size.height,
                            )
                            if (bounds[index] != rect) bounds[index] = rect
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavItem(
    entry: FloatingNavEntry,
    showLabel: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        targetValue = if (entry.selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 300, easing = SmoothFadeInEasing),
        label = "navItemContent",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(width)
            .height(BarHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = entry.onClick,
            )
            .semantics {
                selected = entry.selected
                role = Role.Tab
                contentDescription = entry.title
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            BadgedBox(
                badge = { entry.badge?.invoke() },
            ) {
                Icon(
                    painter = entry.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(IconSize),
                )
            }
            AnimatedVisibility(
                visible = showLabel,
                enter = expandHorizontally(
                    animationSpec = tween(durationMillis = LabelDuration, easing = LabelMorphEasing),
                    expandFrom = Alignment.Start,
                ) + fadeIn(animationSpec = tween(durationMillis = LabelDuration, easing = SmoothFadeInEasing)),
                exit = shrinkHorizontally(
                    animationSpec = tween(durationMillis = LabelDuration, easing = LabelMorphEasing),
                    shrinkTowards = Alignment.Start,
                ) + fadeOut(animationSpec = tween(durationMillis = LabelDuration - 100, easing = SmoothFadeOutEasing)),
            ) {
                Text(
                    text = entry.title,
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = LabelGap),
                )
            }
        }
    }
}
