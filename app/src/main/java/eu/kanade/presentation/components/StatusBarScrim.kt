package eu.kanade.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * Port of DropSauce's StatusBarScrim: a plain colour fade that holds strong across the status bar
 * and then fades out smoothly (monotone cubic Hermite over the bar, cubic tail below it).
 */
object StatusBarScrim {

    /** Status bar plus half a bar height of tail below it. */
    const val HEIGHT_FACTOR = 1.5f
    private const val BAR_FRACTION = 1f / HEIGHT_FACTOR

    private val BAR_STOPS = floatArrayOf(0.97f, 0.93f, 0.74f, 0.28f)

    private const val STOP_COUNT = 64

    private val alphas = FloatArray(STOP_COUNT) { alphaAt(it / (STOP_COUNT - 1f), BAR_STOPS) }

    fun brush(color: Color): Brush {
        val a = alphas
        return Brush.verticalGradient(
            colorStops = Array(STOP_COUNT) { i ->
                (i / (STOP_COUNT - 1f)) to color.copy(alpha = a[i])
            },
        )
    }

    private fun alphaAt(t: Float, stops: FloatArray): Float {
        val segments = stops.size - 1
        val span = BAR_FRACTION / segments
        if (t <= BAR_FRACTION) {
            val i = (t / span).toInt().coerceAtMost(segments - 1)
            val s = (t - i * span) / span
            return hermite(
                p0 = stops[i],
                p1 = stops[i + 1],
                m0 = tangent(i, span, stops) * span,
                m1 = tangent(i + 1, span, stops) * span,
                s = s,
            )
        }
        val tailSpan = 1f - BAR_FRACTION
        val v = (t - BAR_FRACTION) / tailSpan
        val a = stops.last()
        val b = tangent(segments, span, stops) * tailSpan + 3f * a
        return (1f - v).pow(3) * (a + b * v)
    }

    private fun tangent(i: Int, span: Float, stops: FloatArray): Float {
        val secant = { k: Int -> (stops[k + 1] - stops[k]) / span }
        return when (i) {
            0 -> secant(0)
            stops.lastIndex -> secant(stops.size - 2)
            else -> (secant(i - 1) + secant(i)) / 2f
        }
    }

    private fun hermite(p0: Float, p1: Float, m0: Float, m1: Float, s: Float): Float {
        val s2 = s * s
        val s3 = s2 * s
        return (2f * s3 - 3f * s2 + 1f) * p0 +
            (s3 - 2f * s2 + s) * m0 +
            (-2f * s3 + 3f * s2) * p1 +
            (s3 - s2) * m1
    }
}

fun Modifier.statusBarScrim(color: Color): Modifier = drawBehind {
    drawRect(brush = StatusBarScrim.brush(color))
}

/**
 * Same DropSauce fade, but for a whole top bar: the strong part covers this element (status bar and
 * toolbar), the soft tail runs half its height below it. Draws behind the content.
 */
fun Modifier.topBarScrim(color: Color): Modifier = drawBehind {
    drawRect(
        brush = StatusBarScrim.brush(color),
        size = Size(size.width, size.height * StatusBarScrim.HEIGHT_FACTOR),
    )
}
