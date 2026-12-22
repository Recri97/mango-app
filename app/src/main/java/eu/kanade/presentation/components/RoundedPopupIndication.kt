package eu.kanade.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Mango -->
/**
 * Pressed / hovered / focused overlay with rounded corners, instead of the default rectangular ripple.
 * The radius is half of the shorter side but never more than 16dp, so it also fits pill shaped rows.
 */
object RoundedPopupIndication : IndicationNodeFactory {

    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource)

    override fun equals(other: Any?): Boolean = other === RoundedPopupIndication

    override fun hashCode(): Int = -1

    private class Node(
        private val interactionSource: InteractionSource,
    ) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

        private val presses = mutableListOf<PressInteraction.Press>()
        private var hovers = 0
        private var focused = false
        private val alpha = Animatable(0f)
        private var fade: Job? = null

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> presses.add(interaction)
                        is PressInteraction.Release -> presses.remove(interaction.press)
                        is PressInteraction.Cancel -> presses.remove(interaction.press)
                        is HoverInteraction.Enter -> hovers++
                        is HoverInteraction.Exit -> hovers = (hovers - 1).coerceAtLeast(0)
                        is FocusInteraction.Focus -> focused = true
                        is FocusInteraction.Unfocus -> focused = false
                    }
                    val target = when {
                        presses.isNotEmpty() -> PressedAlpha
                        focused -> FocusedAlpha
                        hovers > 0 -> HoveredAlpha
                        else -> 0f
                    }
                    fade?.cancel()
                    fade = launch {
                        if (target > 0f) {
                            // Shown at once: on a quick tap inside a scrollable menu the release arrives together
                            // with the press, so an animated fade-in would be cancelled before it was ever drawn
                            alpha.snapTo(target)
                            invalidateDraw()
                        } else {
                            if (interaction is PressInteraction.Release) delay(MinPressedMillis)
                            alpha.animateTo(0f, tween(durationMillis = 160)) { invalidateDraw() }
                        }
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val a = alpha.value
            if (a > 0f) {
                val radius = minOf(size.minDimension / 2f, 16.dp.toPx())
                drawRoundRect(
                    color = currentValueOf(LocalContentColor).copy(alpha = a),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
        }
    }

    /** How long the overlay stays after the finger is lifted, so a normal tap is visible too. */
    private const val MinPressedMillis = 100L
    private const val PressedAlpha = 0.12f
    private const val FocusedAlpha = 0.12f
    private const val HoveredAlpha = 0.08f
}

/** Everything inside gets the rounded pressed overlay (menus, dialog bodies). */
@Composable
fun ProvideRoundedPopupIndication(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIndication provides RoundedPopupIndication, content = content)
}
// Mango <--
