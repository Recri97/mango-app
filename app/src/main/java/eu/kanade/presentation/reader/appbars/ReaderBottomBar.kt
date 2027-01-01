package eu.kanade.presentation.reader.appbars

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.floatingBorder
import eu.kanade.tachiyomi.ui.reader.setting.ReaderDockControl
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.Slider

// Mango: reader dock in the style of DropSauce

/** One entry of the dock. An item without an [icon] is the place of the page slider. */
data class ReaderDockItem(
    val key: String,
    val label: String,
    val icon: Painter?,
    val enabled: Boolean = true,
    val onClick: () -> Unit = {},
)

@Composable
fun ReaderDock(
    items: List<ReaderDockItem>,
    isRtl: Boolean,
    currentPage: Int,
    currentPageText: String,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonCount = items.count { it.icon != null }
    val hasSlider = buttonCount < items.size
    val shape = RoundedCornerShape(50)

    // Chapter buttons keep their side whatever the system direction is, the slider follows the viewer
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Same sizes as DropSauce: 48dp slots, 400dp of controls at least when there is room
            val hasPrevious = items.any { it.key == ReaderDockControl.PreviousChapter.value }
            val previousGap: Dp = if (hasPrevious) 8.dp else 0.dp
            val desired = maxOf(400.dp, 48.dp * buttonCount + previousGap + if (hasSlider) 112.dp else 0.dp)
            val width = minOf(maxWidth, desired + 32.dp)
            val content = width - 32.dp - previousGap
            val slot: Dp = if (hasSlider) {
                ((content - 88.dp) / buttonCount.coerceAtLeast(1)).coerceIn(24.dp, 48.dp)
            } else {
                content / buttonCount.coerceAtLeast(1)
            }
            Row(
                modifier = Modifier
                    .width(width)
                    .height(80.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, shape)
                    .floatingBorder(shape)
                    // Taps between the buttons stay off the page behind
                    .pointerInput(Unit) {}
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    key(item.key) {
                        if (item.icon == null) {
                            DockSlider(
                                isRtl = isRtl,
                                currentPage = currentPage,
                                currentPageText = currentPageText,
                                totalPages = totalPages,
                                onPageIndexChange = onPageIndexChange,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 22.dp),
                            )
                        } else {
                            DockButton(item, item.icon, Modifier.width(slot))
                        }
                        if (item.key == ReaderDockControl.PreviousChapter.value) {
                            Spacer(Modifier.width(previousGap))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DockButton(
    item: ReaderDockItem,
    icon: Painter,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val tooltipState = rememberTooltipState()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // The press highlight squares off while held
    val corner by animateDpAsState(
        targetValue = if (isPressed) 8.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "dockButtonCorner",
    )
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(item.label) } },
        state = tooltipState,
        enableUserInput = false,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = item.enabled,
                    role = Role.Button,
                    onLongClick = { scope.launch { tooltipState.show() } },
                    onClick = item.onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
                    .indication(interactionSource, ripple()),
            )
            Icon(
                painter = icon,
                contentDescription = item.label,
                modifier = Modifier.size(24.dp),
                tint = if (item.enabled) colors.primary else colors.onSurface.copy(alpha = 0.38f),
            )
        }
    }
}

/** The page slider, with the page number floating above the thumb while it is dragged. */
@Composable
private fun DockSlider(
    isRtl: Boolean,
    currentPage: Int,
    currentPageText: String,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (totalPages <= 1) {
        Box(modifier)
        return
    }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(currentPage) {
        if (isDragged) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Slider(
                value = currentPage,
                valueRange = 1..totalPages,
                steps = 0, // the dots are drawn by the track below
                onValueChange = {
                    if (it != currentPage) onPageIndexChange(it - 1)
                },
                interactionSource = interactionSource,
                track = { DottedTrack(it, currentPage, totalPages) },
            )
        }
        if (isDragged || isPressed) {
            val fraction = (currentPage - 1).toFloat() / (totalPages - 1)
            val position = if (isRtl) 1f - fraction else fraction
            Text(
                text = "$currentPageText / $totalPages",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints())
                        layout(0, 0) {
                            placeable.place(
                                x = (width * position).roundToInt() - placeable.width / 2,
                                y = -placeable.height - 8.dp.roundToPx(),
                            )
                        }
                    }
                    .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/** The Material track with DropSauce's dots: one for every page, or as many as fit. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DottedTrack(
    sliderState: SliderState,
    currentPage: Int,
    totalPages: Int,
) {
    val activeColor = MaterialTheme.colorScheme.onPrimary
    val inactiveColor = MaterialTheme.colorScheme.onSecondaryContainer
    Box {
        SliderDefaults.Track(sliderState = sliderState, drawStopIndicator = null)
        Canvas(Modifier.matchParentSize()) {
            val inset = 6.dp.toPx()
            val length = size.width - 2 * inset
            if (length <= 0f) return@Canvas
            val count = minOf(totalPages, (length / 8.dp.toPx()).toInt() + 1)
            if (count < 2) return@Canvas
            val fraction = (currentPage - 1).toFloat() / (totalPages - 1)
            val thumbX = size.width * fraction
            repeat(count) { i ->
                val dotFraction = i.toFloat() / (count - 1)
                val x = inset + length * dotFraction
                // Keep the gap around the thumb empty
                if (abs(x - thumbX) > 9.dp.toPx()) {
                    drawCircle(
                        color = if (dotFraction <= fraction) activeColor else inactiveColor,
                        radius = 2.dp.toPx(),
                        center = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - x else x, center.y),
                    )
                }
            }
        }
    }
}
