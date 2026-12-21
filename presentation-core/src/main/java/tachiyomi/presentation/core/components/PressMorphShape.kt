package tachiyomi.presentation.core.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
        val radius = lerp(rest, pressed, progress).coerceIn(0f, half)
        return RoundedCornerShape(topStart = radius, topEnd = radius, bottomEnd = radius, bottomStart = radius)
            .createOutline(size, layoutDirection, density)
    }
}

/**
 * Press progress, same behaviour as DropSauce's chips: a fast critically damped spring takes it to 1 on press; on
 * release, if it has not got there yet (quick tap) it first finishes, then settles back to 0 with a bouncy spring.
 */
@Composable
fun rememberPressProgress(pressed: Boolean): Float {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            pulse.animateTo(1f, ExpandSpring)
        } else {
            if (pulse.value == 0f && !pulse.isRunning) return@LaunchedEffect
            if (pulse.value < 0.9f) pulse.animateTo(1f, ExpandSpring)
            pulse.animateTo(0f, SettleSpring)
        }
    }
    return pulse.value
}

private val ExpandSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 2200f,
    visibilityThreshold = 0.1f,
)
private val SettleSpring = spring<Float>(dampingRatio = 0.5f, stiffness = 900f)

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
