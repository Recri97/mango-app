package eu.kanade.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import eu.kanade.domain.ui.UiPreferences
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import android.view.View
import android.view.ViewGroup
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.DrawScope

private const val RevealMillis = 380
private const val ExitMillis = 160
private const val WidthShare = 0.55f
private const val FadeShare = 0.30f

// Same curves as DropSauce's PopupMenuRevealTransition.
private val WidthEasing = CubicBezierEasing(0f, 0f, 0.2f, 1f)
private val HeightEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private val MenuCorner = 24.dp
// Room around the card so its (hardware) shadow is not clipped by the popup window.
private val ShadowPadding = 12.dp

private class MenuOrigin {
    var fromRight by mutableStateOf(true)
    var fromTop by mutableStateOf(true)
}

private class OverlapPositionProvider(
    private val padPx: Int,
    private val origin: MenuOrigin,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val surfaceW = popupContentSize.width - padPx * 2
        val surfaceH = popupContentSize.height - padPx * 2
        val margin = padPx
        // The menu's corner sits on the anchor button and covers it, like DropSauce.
        val left = (anchorBounds.right - surfaceW)
            .coerceAtMost(windowSize.width - surfaceW - margin)
            .coerceAtLeast(margin)
        var top = anchorBounds.top
        if (top + surfaceH > windowSize.height - margin) top = anchorBounds.bottom - surfaceH
        top = top
            .coerceAtMost(windowSize.height - surfaceH - margin)
            .coerceAtLeast(margin)
        origin.fromRight = anchorBounds.center.x > left + surfaceW / 2
        origin.fromTop = anchorBounds.center.y <= top + surfaceH / 2
        return IntOffset(left - padPx, top - padPx)
    }
}

private class RevealShape(
    private val widthProgress: Float,
    private val heightProgress: Float,
    private val fromRight: Boolean,
    private val fromTop: Boolean,
    private val radius: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val diameter = minOf(r * 2f, size.width, size.height)
        val w = diameter + (size.width - diameter) * widthProgress
        val h = diameter + (size.height - diameter) * heightProgress
        val left = if (fromRight) size.width - w else 0f
        val top = if (fromTop) 0f else size.height - h
        return Outline.Rounded(
            RoundRect(Rect(left, top, left + w, top + h), CornerRadius(r, r)),
        )
    }
}

/**
 * Dropdown menu that unfolds from its anchor corner like DropSauce's popup menu: it covers the
 * anchor button, the width opens quickly, the height eases after it and the items fade in.
 * Place it inside a Box that wraps the button it belongs to.
 *
 * Like DropSauce it is drawn as an overlay inside the app window (no extra Popup window): creating
 * a window per menu and resizing it every frame (inline sub menus) was the main source of lag.
 */
@Composable
fun RevealDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    // Mango: window rectangle to open at instead of the parent of this call (e.g. a tapped chip)
    anchorRect: IntRect? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reveal = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }
    val anchor = remember { mutableStateOf(IntRect.Zero) }

    LaunchedEffect(expanded) {
        if (expanded) {
            exit.snapTo(0f)
            reveal.snapTo(0f)
            visible = true
            // The reveal itself starts from inside the overlay, once it has drawn a first frame.
        } else if (visible) {
            exit.animateTo(1f, tween(durationMillis = ExitMillis, easing = LinearEasing))
            visible = false
        }
    }

    val currentAnchorRect = rememberUpdatedState(anchorRect)
    LaunchedEffect(anchorRect, expanded) {
        anchorRect?.let { anchor.value = it }
    }
    // Zero sized marker: its parent is the box around the anchor button.
    Spacer(
        Modifier.onGloballyPositioned { coordinates ->
            if (currentAnchorRect.value != null) return@onGloballyPositioned
            coordinates.parentLayoutCoordinates?.let { parent ->
                val r = parent.boundsInWindow()
                anchor.value = IntRect(
                    r.left.roundToInt(),
                    r.top.roundToInt(),
                    r.right.roundToInt(),
                    r.bottom.roundToInt(),
                )
            }
        },
    )

    val view = LocalView.current
    val parentContext = rememberCompositionContext()
    val currentContent = rememberUpdatedState(content)
    val currentDismiss = rememberUpdatedState(onDismissRequest)
    val currentModifier = rememberUpdatedState(modifier)

    DisposableEffect(visible) {
        val root = view.rootView as? ViewGroup
        if (!visible || root == null) return@DisposableEffect onDispose { }
        val overlay = ComposeView(view.context).apply {
            setParentCompositionContext(parentContext)
            setContent {
                RevealMenuLayer(
                    reveal = reveal,
                    exit = exit,
                    anchor = anchor,
                    onDismiss = currentDismiss,
                    modifier = currentModifier,
                    content = currentContent,
                )
            }
        }
        root.addView(
            overlay,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        // Mango: when the view that owns this menu leaves the window (e.g. a download queue row that was just cancelled
        // and went to the RecyclerView pool) its composition stops, so the exit animation never ends and the overlay
        // stayed on the screen for good. Close it right away and reset the state so the row can be reused.
        val detachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit

            override fun onViewDetachedFromWindow(v: View) {
                visible = false
                currentDismiss.value()
                root.removeView(overlay)
                overlay.disposeComposition()
            }
        }
        view.addOnAttachStateChangeListener(detachListener)
        onDispose {
            view.removeOnAttachStateChangeListener(detachListener)
            root.removeView(overlay)
            overlay.disposeComposition()
        }
    }
}

@Composable
private fun RevealMenuLayer(
    reveal: Animatable<Float, AnimationVector1D>,
    exit: Animatable<Float, AnimationVector1D>,
    anchor: State<IntRect>,
    onDismiss: State<() -> Unit>,
    modifier: State<Modifier>,
    content: State<@Composable ColumnScope.() -> Unit>,
) {
    val density = LocalDensity.current
    val padPx = with(density) { ShadowPadding.roundToPx() }
    val origin = remember { MenuOrigin() }
    val provider = remember(padPx) { OverlapPositionProvider(padPx, origin) }

    // Mango: popups always have the border
    val border = popupBorder()

    BackHandler { onDismiss.value() }

    // Creating the overlay and composing the items takes a few frames. If the animation clock
    // already ran during that, the first visible frames would jump ahead (looks like lag), so wait
    // until the menu has been laid out and drawn once, then start.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        if (exit.value == 0f) {
            reveal.animateTo(1f, tween(durationMillis = RevealMillis, easing = LinearEasing))
        }
    }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { onDismiss.value() } },
        content = {
            // All animation happens in ONE graphicsLayer. The animated values are only read inside
            // its lambda (draw phase), so the menu items are composed once, not once per frame.
            Box(
                modifier = Modifier
                    .padding(ShadowPadding)
                    .graphicsLayer {
                        val t = reveal.value
                        val e = ExitEasing.transform(exit.value)
                        val widthP = WidthEasing.transform((t / WidthShare).coerceAtMost(1f))
                        val heightP = HeightEasing.transform(t)
                        clip = true
                        // Same trick as DropSauce: the shadow is part of the one layer (drawn by the
                        // GPU from the clip outline), not a separate Modifier.shadow layer.
                        shadowElevation = 3.dp.toPx()
                        shape = RevealShape(
                            widthProgress = widthP,
                            heightProgress = heightP,
                            fromRight = origin.fromRight,
                            fromTop = origin.fromTop,
                            radius = MenuCorner,
                        )
                        // Fade each draw call instead of rendering the menu into an offscreen buffer.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        alpha = (t / FadeShare).coerceIn(0f, 1f) * (1f - e)
                        scaleX = 1f - 0.1f * e
                        scaleY = 1f - 0.1f * e
                        transformOrigin = TransformOrigin(
                            if (origin.fromRight) 1f else 0f,
                            if (origin.fromTop) 0f else 1f,
                        )
                    }
                    // Outline follows the animated reveal shape (drawn inside the clipped layer, so only
                    // its inner half shows: twice the stroke width gives the 1dp line)
                    .drawWithContent {
                        drawContent()
                        if (border != null) {
                            val t = reveal.value
                            val outline = RevealShape(
                                widthProgress = WidthEasing.transform((t / WidthShare).coerceAtMost(1f)),
                                heightProgress = HeightEasing.transform(t),
                                fromRight = origin.fromRight,
                                fromTop = origin.fromTop,
                                radius = MenuCorner,
                            ).createOutline(size, layoutDirection, this)
                            drawOutline(outline, border.brush, style = Stroke(width = border.width.toPx() * 2f))
                        }
                    }
                    // Taps on the card itself must not dismiss the menu.
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Column(
                    modifier = modifier.value
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .widthIn(min = 112.dp, max = 280.dp)
                        // Mango: side gap so the items are not tight against the edge
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .width(IntrinsicSize.Max)
                        .verticalScroll(rememberScrollState()),
                    // Mango: rounded pressed overlay on the items
                    content = {
                        val scope = this
                        ProvideRoundedPopupIndication { content.value.invoke(scope) }
                    },
                )
            }
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val position = provider.calculatePosition(
            anchorBounds = anchor.value,
            windowSize = IntSize(constraints.maxWidth, constraints.maxHeight),
            layoutDirection = layoutDirection,
            popupContentSize = IntSize(placeable.width, placeable.height),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(position)
        }
    }
}


// ---------------------------------------------------------------------------------------------
// Shared pieces for the DropSauce-style bars (selection toolbars, reader, bottom action menus).
// ---------------------------------------------------------------------------------------------

val ToolbarButtonSize = 44.dp
private val ToolbarIconSize = 22.dp
val ToolbarStartShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 8.dp, bottomEnd = 8.dp)
val ToolbarMiddleShape = RoundedCornerShape(8.dp)
val ToolbarEndShape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp)

private const val GradientSteps = 6

private fun smooth(t: Float) = t * t * (3f - 2f * t)

/**
 * Mango: one vertical scrim for every top bar: [color] at 90% alpha at the top fading to 0% at the
 * bottom, eased at both ends so there is no hard edge. The old tuning parameters are ignored.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.topBarGradient(
    color: Color,
    maxAlpha: Float = 1f,
    extend: Dp = 28.dp,
    hold: Boolean = false,
    steps: Int = GradientSteps,
    smoother: Boolean = false,
    alpha: () -> Float = { 1f },
    // Mango: 0..1, how visible the soft tail below the bar is (0 = nothing scrolled under the bar yet)
    tailProgress: () -> Float = { 1f },
    // Mango: plain fill without fade ("Use old UI"), with rounded corners below it while scrolled
    solid: Boolean = false,
    // Mango: distance of the rounded corners from the screen edges (only used with [solid])
    solidInset: Dp = ContentInset,
): Modifier =
    drawBehind {
        val a = alpha()
        if (a <= 0.001f) return@drawBehind
        val c = color.copy(alpha = color.alpha * a)
        if (solid) {
            drawRoundedBar(c, tailProgress().coerceIn(0f, 1f), solidInset.toPx())
            return@drawBehind
        }
        // Mango: one smooth fade over the bar and the tail below it
        val total = size.height + StatusBarScrim.TAIL.toPx() * tailProgress().coerceIn(0f, 1f)
        drawRect(
            brush = StatusBarScrim.brush(c, size.height, total, StatusBarScrim.FADE_INSIDE.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width, total),
        )
    }

// Mango -->
// The corner starts at the edge of the card lists (12dp), so no sliver of a card sticks out beside it
private val ContentCorner = 16.dp
private val ContentInset = 12.dp

/**
 * A solid bar. While content is scrolled under it, two inverted corners below its ends cut that content with a
 * rounded top (DropSauce's RoundedTopShape), [progress] 0..1 growing them in.
 */
private fun DrawScope.drawRoundedBar(color: Color, progress: Float, start: Float) {
    drawRect(color)
    val r = ContentCorner.toPx() * progress
    if (r <= 0.5f) return
    val bottom = size.height
    val end = size.width - start
    // Both shapes also fill the margin outside the corner, so nothing pokes out at the screen edges
    val left = Path().apply {
        moveTo(0f, bottom)
        lineTo(start + r, bottom)
        arcTo(Rect(start, bottom, start + 2 * r, bottom + 2 * r), 270f, -90f, false)
        lineTo(0f, bottom + r)
        close()
    }
    val right = Path().apply {
        moveTo(size.width, bottom)
        lineTo(size.width, bottom + r)
        lineTo(end, bottom + r)
        arcTo(Rect(end - 2 * r, bottom, end, bottom + 2 * r), 0f, -90f, false)
        close()
    }
    drawPath(left, color)
    drawPath(right, color)
}
// Mango <--

/** Soft bottom gradient (transparent at the top, solid at the very bottom). */
fun Modifier.bottomBarGradient(color: Color, maxAlpha: Float = 0.8f): Modifier =
    drawBehind {
        val extra = 0f
        val brush = Brush.verticalGradient(
            colorStops = Array(GradientSteps + 2) { i ->
                if (i <= GradientSteps) {
                    val t = i / GradientSteps.toFloat()
                    (t * 0.7f) to color.copy(alpha = smooth(t) * maxAlpha)
                } else {
                    1f to color.copy(alpha = maxAlpha)
                }
            },
            startY = -extra,
            endY = size.height,
        )
        drawRect(
            brush = brush,
            topLeft = Offset(0f, -extra),
            size = androidx.compose.ui.geometry.Size(size.width, size.height + extra),
        )
    }

@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = toolbarButtonContentColor(),
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(ToolbarButtonSize)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
            modifier = Modifier.size(ToolbarIconSize),
        )
    }
}

/**
 * Colours of every toolbar button, taken from the reader's floating tool: the background is the
 * surface at 3dp elevation and the icons use the accent (primary) colour.
 */
@Composable
fun toolbarButtonColor(): Color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)

@Composable
fun toolbarButtonContentColor(): Color = MaterialTheme.colorScheme.primary

/**
 * Mango: the border around floating bars and buttons is permanently off (the setting was removed).
 * Kept as a function so the many call sites keep working; popups use [popupBorder] and keep theirs.
 */
@Composable
fun floatingBorder(): BorderStroke? = null

/** Border of popups (menus, dialogs): always on. */
@Composable
fun popupBorder(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

@Composable
fun Modifier.floatingBorder(shape: Shape): Modifier {
    val stroke = floatingBorder()
    return if (stroke != null) border(stroke, shape) else this
}

/**
 * Background of cards and preference groups. The surface container tokens of many themes are almost the
 * same as the page colour, so the card is nudged 7% towards the content colour: a bit darker on light
 * themes and a bit lighter on dark ones, which keeps it visible in every theme.
 */
/** Card colour of the manga detail screen (description, chapters, pills): tinted with the primary colour. */
@Composable
fun detailCardColor(): Color =
    lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.primary, 0.12f)

/** Genre chip colour: one step further from the card than [detailCardColor]. */
@Composable
fun detailChipColor(): Color =
    lerp(detailCardColor(), MaterialTheme.colorScheme.primary, 0.20f)

/** Mango: same card colour as v1.15.9 (surface container nudged 7% towards the content colour). */
@Composable
fun cardContainerColor(): Color =
    lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, 0.07f)

/** Background of dialogs: the previous card colour (a bit lighter than the cards). */
@Composable
fun popupContainerColor(): Color =
    lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, 0.07f)

@Composable
fun ToolbarCircle(content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
        content = content,
    )
}

@Composable
fun ToolbarSegment(shape: androidx.compose.ui.graphics.Shape, content: @Composable () -> Unit) {
    Surface(
        shape = shape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
        content = content,
    )
}

/** Top bar shown while selecting items: close, count, select all / invert. */
@Composable
fun SelectionTopBar(
    count: Int,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    modifier: Modifier = Modifier,
    // Mango: the manga details screen keeps the gradient whatever "Use old UI" says
    gradient: Boolean = !LocalOldUi.current,
    // Mango: the details screen uses the softer fade of its own toolbar
    soft: Boolean = false,
) {
    val barColor = if (gradient) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // Mango: screens with their own scrim (Library) turn this gradient off, it dimmed the chips
            .then(
                if (soft) {
                    Modifier.softTopScrim(barColor)
                } else if (LocalToolbarGradient.current) {
                    Modifier.topBarGradient(
                        barColor,
                        // The selection bar has no scroll state: it stays flat
                        tailProgress = { if (gradient) 1f else 0f },
                        solid = !gradient,
                    )
                } else {
                    Modifier
                },
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarCircle {
            ToolbarIconButton(
                icon = MaterialSymbols.Rounded.Close,
                contentDescription = stringResource(MR.strings.action_cancel),
                onClick = onCancel,
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, // Mango
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
        )
        ToolbarSegment(ToolbarStartShape) {
            ToolbarIconButton(
                icon = MaterialSymbols.Rounded.SelectAll,
                contentDescription = stringResource(MR.strings.action_select_all),
                onClick = onSelectAll,
            )
        }
        Spacer(Modifier.size(2.dp))
        ToolbarSegment(ToolbarEndShape) {
            ToolbarIconButton(
                icon = MaterialSymbols.Rounded.FlipToBack,
                contentDescription = stringResource(MR.strings.action_select_inverse),
                onClick = onInvertSelection,
            )
        }
    }
}

/** Floating pill (no selection animation) over a soft bottom gradient. */
/**
 * Mango: soft, adjustable shadow from LibraryM3E.kt (works on Android 11). Put it BEFORE the
 * background. Shared by the nav pill and the action pills.
 */
fun Modifier.softShadow(
    shape: androidx.compose.ui.graphics.Shape,
    color: Color = Color.Black.copy(alpha = 0.7f),
    blur: Dp = 28.dp,
    offsetY: Dp = 10.dp,
): Modifier = drawWithCache {
    // Mango: Paint and Path are built once per size, not on every frame (the pill is redrawn while animating)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        this.color = android.graphics.Color.TRANSPARENT
        setShadowLayer(blur.toPx(), 0f, offsetY.toPx(), color.toArgb())
    }
    val path = androidx.compose.ui.graphics.Path()
    when (val outline = shape.createOutline(size, layoutDirection, this)) {
        is androidx.compose.ui.graphics.Outline.Rectangle -> path.addRect(outline.rect)
        is androidx.compose.ui.graphics.Outline.Rounded -> path.addRoundRect(outline.roundRect)
        is androidx.compose.ui.graphics.Outline.Generic -> path.addPath(outline.path)
    }
    val androidPath = path.asAndroidPath()
    onDrawBehind {
        drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(androidPath, paint) }
    }
}

fun Modifier.pillShadow(shape: androidx.compose.ui.graphics.Shape): Modifier = softShadow(shape)

@Composable
fun FloatingToolbarPill(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Mango: no gradient behind the pill any more, it has a shadow like the nav bar
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().pillShadow(RoundedCornerShape(50)),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = content,
        )
    }
}


/**
 * Screens that draw one shared gradient over their toolbar and tab row (Library, Browse) turn the
 * toolbar's own gradient off with this, so the two do not stack.
 */
val LocalToolbarGradient = compositionLocalOf { true }

/**
 * One DropSauce style gradient over a toolbar plus the tab row below it. Content can scroll under
 * it, because only the top part is strong and the rest fades out.
 *
 * @param height height of the toolbar plus the tab row
 */
@Composable
fun TopBarsScrim(
    height: Dp,
    modifier: Modifier = Modifier,
    // Mango: the part that stays fully opaque (status bar + toolbar). Default: the whole bar.
    solidHeight: Dp = height,
    // Mango: 0..1, how visible the soft tail below the bar is (0 = not scrolled yet)
    tailProgress: () -> Float = { 1f },
    // Mango: old UI only, 0 for screens whose content swipes sideways under the bar (no static side strips)
    solidInset: Dp = 12.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .topBarScrim(
                toolbarFadeColor(),
                solidHeight,
                tailProgress,
                solid = LocalOldUi.current,
                solidInset = solidInset,
            ),
    )
}

/** One place that decides the colour of every toolbar gradient, so they all follow the theme. */
@Composable
fun toolbarFadeColor(): Color =
    if (!LocalOldUi.current) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface

/**
 * Lays its children out as DropSauce-style segmented buttons: every child gets its own rounded
 * background (big radius on the outer corners, small between neighbours) and clips its ripple to it.
 */
@Composable
fun ToolbarActionGroup(
    modifier: Modifier = Modifier,
    joinStart: Boolean = false,
    content: @Composable () -> Unit,
) {
    val color = toolbarButtonColor()
    val borderStroke = floatingBorder()
    val rects = remember { mutableListOf<Rect>() }
    Layout(
        // Icons that use the default content colour get the accent colour too
        content = { CompositionLocalProvider(LocalContentColor provides toolbarButtonContentColor(), content = content) },
        modifier = modifier.drawBehind {
            val outer = 22.dp.toPx()
            val inner = 8.dp.toPx()
            val last = rects.lastIndex
            rects.forEachIndexed { i, r ->
                val startR = if (i == 0 && !joinStart) outer else inner
                val endR = if (i == last) outer else inner
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = r,
                            topLeft = CornerRadius(startR),
                            topRight = CornerRadius(endR),
                            bottomRight = CornerRadius(endR),
                            bottomLeft = CornerRadius(startR),
                        ),
                    )
                }
                drawPath(path, color)
                if (borderStroke != null) {
                    drawPath(path, borderStroke.brush, style = Stroke(width = borderStroke.width.toPx()))
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val gap = 2.dp.roundToPx()
        // Zero-size children (e.g. a dropdown menu host) must not count as segments.
        val shown = placeables.filter { it.width > 0 }
        val width = shown.sumOf { it.width } + gap * (shown.size - 1).coerceAtLeast(0)
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            rects.clear()
            var x = 0
            val last = shown.lastIndex
            var idx = 0
            placeables.forEach { p ->
                val y = (height - p.height) / 2
                if (p.width <= 0) {
                    p.place(x, y)
                    return@forEach
                }
                val startR = if (idx == 0 && !joinStart) 22.dp else 8.dp
                val endR = if (idx == last) 22.dp else 8.dp
                val shape = RoundedCornerShape(
                    topStart = startR,
                    bottomStart = startR,
                    topEnd = endR,
                    bottomEnd = endR,
                )
                p.placeWithLayer(x, y) {
                    clip = true
                    this.shape = shape
                }
                rects.add(Rect(x.toFloat(), y.toFloat(), (x + p.width).toFloat(), (y + p.height).toFloat()))
                idx++
                x += p.width + gap
            }
        }
    }
}

// Mango -->
@androidx.compose.runtime.Composable
fun MenuItemIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
) {
    androidx.compose.material3.Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = androidx.compose.ui.Modifier.size(20.dp),
        tint = tint,
    )
}
// Mango <--
