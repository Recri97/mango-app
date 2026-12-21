package tachiyomi.presentation.core.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay

// Mango -->
/**
 * Shape that is a pill (or [restCorner]) at rest and changes to [pressedCorner] while the element is pressed.
 * [progress] 0f = rest, 1f = pressed.
 */
private class PressMorphShape(
    private val progress: Float,
    private val pressedCorner: Dp?,
    private val restCorner: Dp?,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = size.minDimension / 2f
        val rest = restCorner?.let { with(density) { it.toPx() } }?.coerceAtMost(half) ?: half
        val pressed = pressedCorner?.let { with(density) { it.toPx() } }?.coerceAtMost(half) ?: half
        val radius = lerp(rest, pressed, progress)
        return RoundedCornerShape(topStart = radius, topEnd = radius, bottomEnd = radius, bottomStart = radius)
            .createOutline(size, layoutDirection, density)
    }
}

/**
 * Press progress 0..1: goes to 1 as soon as [pressed] and stays there for at least [MinHold] ms, so a quick tap
 * (shorter than the animation) still shows the whole morph.
 */
@Composable
fun rememberPressProgress(pressed: Boolean): Float {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            shown = true
        } else if (shown) {
            delay(MinHold)
            shown = false
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(110),
        label = "pressMorph",
    )
    return progress
}

private const val MinHold = 140L

/** Animated morph of a button shape while [pressed]. A null [pressedCorner] means a pill. */
@Composable
fun rememberPressMorphShape(
    pressed: Boolean,
    pressedCorner: Dp? = 12.dp,
    restCorner: Dp? = null,
): Shape {
    val progress = rememberPressProgress(pressed)
    return remember(progress, pressedCorner, restCorner) { PressMorphShape(progress, pressedCorner, restCorner) }
}

@Composable
fun rememberPressMorphShape(
    interactionSource: InteractionSource,
    pressedCorner: Dp? = 12.dp,
    restCorner: Dp? = null,
): Shape {
    val pressed by interactionSource.collectIsPressedAsState()
    return rememberPressMorphShape(pressed, pressedCorner, restCorner)
}

/** Reports finger down / up on this element without consuming anything (for content with its own click handling). */
fun Modifier.observePress(onPressChange: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            onPressChange(event.changes.any { it.pressed })
        }
    }
}
// Mango <--
