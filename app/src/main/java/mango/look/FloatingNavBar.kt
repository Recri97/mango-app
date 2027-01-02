package mango.look

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    // The navigation bar colours of the theme
    val pillColor = colors.secondaryContainer
    val barColor = colors.surfaceContainer

    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    val navScroll = rememberScrollState()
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

    // Keep the selected tab in view when the bar is scrollable
    val selectedBounds = if (selectedIndex >= 0) bounds[selectedIndex] else null
    LaunchedEffect(selectedIndex, selectedBounds?.left) {
        val r = selectedBounds ?: return@LaunchedEffect
        if (navScroll.maxValue > 0) {
            navScroll.animateScrollTo((r.left - 24f).roundToInt().coerceIn(0, navScroll.maxValue))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 32.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .wrapContentWidth()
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
                    // No border, a shadow instead
                    .softShadow(BarShape)
                    .background(color = barColor, shape = BarShape),
            )
            Row(
                modifier = Modifier
                    // At large display sizes the tabs no longer fit: the bar scrolls sideways
                    .horizontalScroll(navScroll)
                    // Neiro sized bar (64dp) and pill (48dp)
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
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
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(centerX - width / 2f, top),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(height / 2f, height / 2f),
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                entries.forEachIndexed { index, entry ->
                    FloatingNavItem(
                        entry = entry,
                        showLabel = showLabels && index == labelOwner,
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
            .height(48.dp)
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
            modifier = Modifier.padding(horizontal = 12.dp),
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
                    modifier = Modifier.size(24.dp),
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
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/** A wide, soft shadow under the bar. */
internal fun Modifier.softShadow(shape: Shape): Modifier = drawWithCache {
    // Paint and path are built once per size, not on every frame of the pill animation
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.TRANSPARENT
        setShadowLayer(28.dp.toPx(), 0f, 10.dp.toPx(), Color.Black.copy(alpha = 0.7f).toArgb())
    }
    val path = Path()
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is Outline.Rectangle -> path.addRect(outline.rect)
        is Outline.Rounded -> path.addRoundRect(outline.roundRect)
        is Outline.Generic -> path.addPath(outline.path)
    }
    val androidPath = path.asAndroidPath()
    onDrawBehind {
        drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(androidPath, paint) }
    }
}
