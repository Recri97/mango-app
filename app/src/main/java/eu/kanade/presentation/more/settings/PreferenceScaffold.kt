package eu.kanade.presentation.more.settings

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.layout
import eu.kanade.presentation.components.rememberTitleListScrollFade
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun PreferenceScaffold(
    titleRes: StringResource,
    actions: @Composable RowScope.() -> Unit = {},
    onBackPressed: (() -> Unit)? = null,
    itemsProvider: @Composable () -> List<Preference>,
) {
    // KMK -->
    val listState = rememberLazyListState()
    val collapsed = rememberTitleCollapsed(listState)
    val tailProgress = rememberTitleListScrollFade(listState)
    val title = stringResource(titleRes)
    // KMK <--
    Box {
    Scaffold(
        topBar = {
            AppBar(
                titleContent = { },
                navigateUp = onBackPressed,
                actions = actions,
                scrollBehavior = it,
                tailProgressOverride = tailProgress,
            )
        },
        content = { contentPadding ->
            PreferenceScreen(
                items = itemsProvider(),
                contentPadding = contentPadding,
                state = listState,
                header = { SettingsLargeTitle(title, collapsed) },
            )
        },
    )
    SettingsTitleOverlay(title, collapsed)
    }
}

/** 0f..1f: how far the large title has been scrolled away (follows the finger). */
@Composable
fun rememberTitleCollapsed(state: LazyListState): Float {
    val fallbackPx = with(LocalDensity.current) { 60.dp.toPx() }
    val progress by remember(state) {
        derivedStateOf {
            if (state.firstVisibleItemIndex > 0) {
                1f
            } else {
                // Collapse completes exactly when the title placeholder has scrolled away,
                // so there is no jump when the list index changes.
                val size = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.toFloat() ?: fallbackPx
                (state.firstVisibleItemScrollOffset / size.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
        }
    }
    return progress
}

/** Invisible placeholder that only reserves the height of the large title in the list. */
@Composable
fun SettingsLargeTitle(text: String, progress: Float) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .graphicsLayer { alpha = 0f }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
    )
}

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * The one and only visible title. It is drawn above the whole screen (not inside the app bar, which
 * would clip it) and moves/shrinks from the large-title spot to the app bar spot following the scroll.
 * Place it AFTER the Scaffold inside a Box.
 */
@Composable
fun SettingsTitleOverlay(text: String, progress: Float) {
    // The overlay is padded with the status bar inset through layout, exactly like the app bar, so
    // the title never jumps when the inset is delivered late (e.g. after the theme change recreates
    // the activity). Everything below is relative to the area under the status bar.
    // Full-screen layer so the title can travel anywhere. Like DropSauce's CollapsingToolbarLayout
    // (titleCollapseMode = scale) the title moves on a straight line and scales linearly; the area
    // of the back button is punched out so the title passes *behind* the button instead of over it.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .windowInsetsPadding(WindowInsets.statusBars)
            .drawWithContent {
                drawContent()
                drawCircle(
                    color = Color.Black,
                    radius = 23.dp.toPx(),
                    center = Offset(35.5.dp.toPx(), 32.dp.toPx()),
                    blendMode = BlendMode.Clear,
                )
            },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .layout { measurable, constraints ->
                    // Full width while expanded (no early ellipsis), room for one action when collapsed.
                    val collapsedScale = 22f / 28f
                    val expandedMax = constraints.maxWidth - 32.dp.roundToPx()
                    val collapsedMax = ((constraints.maxWidth - 72.dp.toPx() - 64.dp.toPx()) / collapsedScale).roundToInt()
                    val maxW = lerpF(expandedMax.toFloat(), collapsedMax.toFloat(), progress)
                        .roundToInt()
                        .coerceAtLeast(0)
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxW))
                    val x = lerpF(16.dp.toPx(), 72.dp.toPx(), progress)
                    val centerY = lerpF(93.dp.toPx(), 32.dp.toPx(), progress)
                    val scale = lerpF(1f, 22f / 28f, progress)
                    layout(placeable.width, placeable.height) {
                        placeable.placeWithLayer(
                            x.roundToInt(),
                            (centerY - placeable.height / 2f).roundToInt(),
                        ) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                    }
                },
        )
    }
}
