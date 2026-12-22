package eu.kanade.presentation.more.settings.widget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

private val options = mapOf(
    ThemeMode.SYSTEM to MR.strings.theme_system,
    ThemeMode.LIGHT to MR.strings.theme_light,
    ThemeMode.DARK to MR.strings.theme_dark,
)

@Composable
internal fun AppThemeModePreferenceWidget(
    value: ThemeMode,
    onItemClick: (ThemeMode) -> Unit,
) {
    // Mango: Light / Dark recreates the activity, so apply the mode only after the tap morph has played
    val scope = rememberCoroutineScope()
    var pending by remember(value) { mutableStateOf(value) }
    var applyJob by remember { mutableStateOf<Job?>(null) }
    BasePreferenceWidget(
        subcomponent = {
            // Mango: connected button group (2dp gap), the chosen button is a full pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PrefsHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.onEachIndexed { index, (mode, labelRes) ->
                    ThemeModeButton(
                        label = stringResource(labelRes),
                        selected = mode == pending,
                        isFirst = index == 0,
                        isLast = index == options.size - 1,
                        onClick = {
                            pending = mode
                            applyJob?.cancel()
                            applyJob = scope.launch {
                                delay(APPLY_DELAY_MS)
                                onItemClick(mode)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    )
}

private const val APPLY_DELAY_MS = 300L

@Composable
private fun ThemeModeButton(
    label: String,
    selected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val height = 44.dp
    val start by animateDpAsState(if (selected || isFirst) height / 2 else 8.dp, label = "themeStart")
    val end by animateDpAsState(if (selected || isLast) height / 2 else 8.dp, label = "themeEnd")
    val container by animateColorAsState(
        if (selected) {
            colors.primary
        } else {
            // Mango: clearly lighter than the card it sits on, in every theme
            lerp(eu.kanade.presentation.components.cardContainerColor(), colors.onSurface, 0.14f)
        },
        label = "themeContainer",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSurface,
        label = "themeContent",
    )
    // Mango: while held or tapped, the corners facing the neighbour get less rounded (first / last button only on their inner side)
    val pressSource = remember { MutableInteractionSource() }
    val press = tachiyomi.presentation.core.components.rememberTapPressProgress(pressSource)
    val less = 4.dp
    val startPressed = if (isFirst && !isLast) start else minOf(start, less)
    val endPressed = if (isLast && !isFirst) end else minOf(end, less)
    val startNow = start + (startPressed - start) * press
    val endNow = end + (endPressed - end) * press
    Row(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(topStart = startNow, bottomStart = startNow, topEnd = endNow, bottomEnd = endNow))
            .background(container)
            .clickable(
                interactionSource = pressSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Text(text = label, color = content, style = MaterialTheme.typography.labelLarge)
    }
}
