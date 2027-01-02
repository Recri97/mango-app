package mango.look

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A pill (or [restCorner]) at rest, [pressedCorner] while held. */
private class PressMorphShape(
    private val progress: Float,
    private val pressedCorner: Dp,
    private val restCorner: Dp?,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = size.minDimension / 2f
        val rest = restCorner?.let { with(density) { it.toPx() } }?.coerceAtMost(half) ?: half
        val pressed = with(density) { pressedCorner.toPx() }.coerceAtMost(half)
        val radius = lerp(rest, pressed, progress).coerceIn(0f, half)
        return RoundedCornerShape(radius).createOutline(size, layoutDirection, density)
    }
}

private val ExpandSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 2200f,
    visibilityThreshold = 0.1f,
)
private val SettleSpring = spring<Float>(dampingRatio = 0.5f, stiffness = 900f)

/** Driven by the press events, so that a quick tap inside a scrolling list still animates. */
@Composable
fun rememberPressMorphShape(
    interactionSource: InteractionSource,
    pressedCorner: Dp = 6.dp,
    restCorner: Dp? = null,
): Shape {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(interactionSource) {
        var expand: Job? = null
        var settle: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    settle?.cancel()
                    expand = launch { pulse.animateTo(1f, ExpandSpring) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    settle = launch {
                        expand?.join()
                        pulse.animateTo(0f, SettleSpring)
                    }
                }
            }
        }
    }
    val progress = pulse.value
    return remember(progress, pressedCorner, restCorner) { PressMorphShape(progress, pressedCorner, restCorner) }
}
