package eu.kanade.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

// Mango -->
/**
 * Shape that is a pill (or [restCorner]) at rest and becomes less rounded ([pressedCorner]) while the
 * element is held down. [progress] 0f = rest, 1f = pressed.
 */
private class PressMorphShape(
    private val progress: Float,
    private val pressedCorner: Dp,
    private val restCorner: Dp?,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = size.minDimension / 2f
        val rest = restCorner?.let { with(density) { it.toPx() } }?.coerceAtMost(half) ?: half
        val pressed = with(density) { pressedCorner.toPx() }.coerceAtMost(half)
        val radius = lerp(rest, pressed, progress)
        return RoundedCornerShape(topStart = radius, topEnd = radius, bottomEnd = radius, bottomStart = radius)
            .createOutline(size, layoutDirection, density)
    }
}

/** Animated [PressMorphShape] driven by the press state of [interactionSource]. */
@Composable
fun rememberPressMorphShape(
    interactionSource: InteractionSource,
    pressedCorner: Dp = 12.dp,
    restCorner: Dp? = null,
): Shape {
    val pressed by interactionSource.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(120),
        label = "pressMorph",
    )
    return remember(progress, pressedCorner, restCorner) { PressMorphShape(progress, pressedCorner, restCorner) }
}
// Mango <--
