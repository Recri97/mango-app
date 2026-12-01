package tachiyomi.presentation.core.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // KMK -->
        // "Contained" look like Material 3 / DropSauce: shape on a round container.
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            LoadingIndicator(
                modifier = Modifier.size(44.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        // KMK <--
    }
}

// KMK -->
// Same sequence/timing as Material 3's LoadingIndicator (SoftBurst, Cookie9, Pentagon, Pill, Sunny,
// Cookie4, Oval): a new shape every 650ms, global rotation 4666ms, plus ~154 degrees per morph (loops seamlessly).
private const val SHAPE_COUNT = 7
private const val SHAPE_MS = 650
private const val GLOBAL_ROTATION_MS = 4666

/** Polar radius (about 1.0) of the i-th shape at angle [a]. */
private fun shapeRadius(i: Int, a: Float): Float = when (i) {
    0 -> 1f + 0.12f * cos(10f * a) + 0.03f * cos(20f * a) // soft burst
    1 -> 1f + 0.08f * cos(9f * a) // cookie 9
    2 -> 1f + 0.09f * cos(5f * a) // pentagon
    3 -> 1f + 0.24f * cos(2f * a) // pill
    4 -> 1f + 0.10f * cos(8f * a) + 0.03f * cos(16f * a) // sunny
    5 -> 1f + 0.13f * cos(4f * a) // cookie 4
    else -> 1f + 0.09f * cos(2f * a) // oval
}

/** Snappy spring-like morph that settles in the first ~45% of each interval, then holds. */
private fun smooth(t: Float): Float {
    val x = (t / 0.45f).coerceIn(0f, 1f)
    val e = 1f - (1f - x) * (1f - x) * (1f - x)
    // tiny overshoot like the spring
    return e + 0.04f * sin(PI.toFloat() * x) * (1f - x)
}

/** Rotating shape that keeps morphing through several shapes (pentagon, oval, flower, clover, burst). */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "loading")
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(GLOBAL_ROTATION_MS, easing = LinearEasing)),
        label = "rotation",
    )
    val morph = transition.animateFloat(
        initialValue = 0f,
        targetValue = SHAPE_COUNT.toFloat(),
        animationSpec = infiniteRepeatable(tween(SHAPE_COUNT * SHAPE_MS, easing = LinearEasing)),
        label = "morph",
    )
    Canvas(modifier = modifier.size(48.dp)) {
        val p = morph.value
        val from = floor(p).toInt() % SHAPE_COUNT
        val to = (from + 1) % SHAPE_COUNT
        val t = smooth(p - floor(p))
        val base = size.minDimension / 2f / 1.25f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val steps = 144
        val path = Path()
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * 2f * PI.toFloat()
            val r0 = shapeRadius(from, a)
            val r1 = shapeRadius(to, a)
            val r = base * (r0 + (r1 - r0) * t)
            val x = cx + r * cos(a)
            val y = cy + r * sin(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        rotate(rotation.value + (floor(p) + t) * (1080f / SHAPE_COUNT)) { drawPath(path, color) }
    }
}

/**
 * Circular progress arc whose ring wiggles (travelling wave). Indeterminate when [progress] is null.
 */
@Composable
fun WigglyProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.5.dp,
    progress: (() -> Float)? = null,
) {
    val transition = rememberInfiniteTransition(label = "wiggly")
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "rotation",
    )
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "phase",
    )
    val sweep = transition.animateFloat(
        initialValue = 0.04f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    val determinate = progress?.let {
        animateFloatAsState(targetValue = it().coerceIn(0f, 1f), label = "progress").value
    }
    Canvas(modifier = modifier.size(40.dp)) {
        val stroke = strokeWidth.toPx()
        val amp = stroke * 0.4f
        val radius = (size.minDimension - stroke) / 2f - amp
        val cx = size.width / 2f
        val cy = size.height / 2f
        val waves = (2f * PI.toFloat() * radius / 9.dp.toPx()).toInt().coerceIn(6, 14).toFloat()
        val steps = 180

        fun arc(startRad: Float, sweepRad: Float, wavy: Boolean): Path {
            val path = Path()
            val n = (steps * (sweepRad / (2f * PI.toFloat()))).toInt().coerceAtLeast(2)
            for (i in 0..n) {
                val a = startRad + sweepRad * i / n
                val r = if (wavy) radius + amp * sin(waves * a - phase.value) else radius
                val pt = Offset(cx + r * cos(a), cy + r * sin(a))
                if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            return path
        }

        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val full = 2f * PI.toFloat()
        // plain (non-wavy) track
        drawPath(arc(0f, full * 0.999f, false), color.copy(alpha = 0.25f), style = style)

        val startDeg = if (determinate == null) rotation.value else -90f + rotation.value * 0.25f
        val sweepFrac = determinate ?: sweep.value
        if (sweepFrac > 0.005f) {
            val startRad = startDeg * PI.toFloat() / 180f
            // only the active arc wiggles
            drawPath(arc(startRad, full * sweepFrac, true), color, style = style)
        }
    }
}

/** Drop-in replacement for material3's CircularProgressIndicator that draws the wiggly ring. */
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 2.5.dp,
    progress: (() -> Float)? = null,
) {
    WigglyProgressIndicator(modifier = modifier, color = color, strokeWidth = strokeWidth, progress = progress)
}
// KMK <--
