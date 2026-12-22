package tachiyomi.presentation.core.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.ripple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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

/**
 * Same as [rememberPressProgress], but driven by the press events themselves. A quick tap inside a scrollable list
 * emits press and release at the same time, so a "pressed" state never turns true and nothing would animate.
 */
@Composable
fun rememberTapPressProgress(interactionSource: InteractionSource): Float {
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
    return pulse.value
}

private val ExpandSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 2200f,
    visibilityThreshold = 0.1f,
)
private val SettleSpring = spring<Float>(dampingRatio = 0.5f, stiffness = 900f)

/** Corner of a pill button while it is held. */
val DefaultPressedCorner: Dp = 6.dp

/** Animated morph of a button shape while [pressed]. A null [pressedCorner] means a pill. */
@Composable
fun rememberPressMorphShape(
    pressed: Boolean,
    pressedCorner: Dp? = DefaultPressedCorner,
    restCorner: Dp? = null,
): Shape {
    val progress = rememberPressProgress(pressed)
    return remember(progress, pressedCorner, restCorner) { PressMorphShape(progress, pressedCorner, restCorner) }
}

@Composable
fun rememberPressMorphShape(
    interactionSource: InteractionSource,
    pressedCorner: Dp? = DefaultPressedCorner,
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

/**
 * Container that clips to the press morph shape, draws its [color] and a pressed tint ([tint]) in that same shape, so
 * the overlay always follows the real (morphing) shape of the button. The ripple of the content is switched off,
 * because it would be clipped to the shape of the inner button instead.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PressMorphBox(
    pressed: Boolean,
    color: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    pressedCorner: Dp? = DefaultPressedCorner,
    restCorner: Dp? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val progress = rememberPressProgress(pressed)
    val shape = remember(progress, pressedCorner, restCorner) { PressMorphShape(progress, pressedCorner, restCorner) }
    val noRipple = remember { ripple(color = Color.Transparent) }
    // Both the indication and the Material 3 ripple are switched off: the inner button would otherwise draw its own
    // pressed layer in its own (pill) shape on top of the morphing background
    CompositionLocalProvider(
        LocalIndication provides noRipple,
        LocalRippleConfiguration provides null,
    ) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(color)
                .drawWithContent {
                    drawContent()
                    if (progress > 0f) drawRect(tint.copy(alpha = 0.08f * progress.coerceIn(0f, 1f)))
                },
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** Gets a little bigger while [pressed] (like the round corner buttons of DropSauce). */
@Composable
fun Modifier.pressScale(pressed: Boolean, scale: Float = 1.3f): Modifier {
    val progress = rememberPressProgress(pressed)
    return this.graphicsLayer {
        val value = 1f + (scale - 1f) * progress
        scaleX = value
        scaleY = value
    }
}
// Mango <--
