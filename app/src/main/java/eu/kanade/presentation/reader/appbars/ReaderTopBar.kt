package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.RevealDropdownMenu
import eu.kanade.presentation.components.StatusBarScrim
import eu.kanade.presentation.components.ToolbarCircle
import eu.kanade.presentation.components.ToolbarEndShape
import eu.kanade.presentation.components.ToolbarIconButton
import eu.kanade.presentation.components.ToolbarSegment
import eu.kanade.presentation.components.ToolbarStartShape
import kotlin.math.sqrt
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ReaderTopBar(
    mangaTitle: String?,
    chapterTitle: String?,
    navigateUp: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,
    // Autoscroll / E-Hentai tools, now living in the overflow menu
    isAutoScroll: Boolean,
    isAutoScrollEnabled: Boolean,
    onToggleAutoscroll: (Boolean) -> Unit,
    autoScrollFrequency: String,
    onSetAutoScrollFrequency: (String) -> Unit,
    onClickAutoScrollHelp: () -> Unit,
    onClickRetryAll: () -> Unit,
    onClickRetryAllHelp: () -> Unit,
    onClickBoostPage: () -> Unit,
    onClickBoostPageHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // DropSauce style fade in the theme's surface colour
            .readerTopScrim(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarCircle {
            ToolbarIconButton(
                icon = MaterialSymbols.AutoMirroredRounded.ArrowBack,
                contentDescription = stringResource(MR.strings.action_bar_up_description),
                onClick = navigateUp,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .heightIn(min = 44.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            // Wide halo in the surface colour (drawn twice, see HaloText) keeps the text readable
            // even where the fade is thin.
            val haloShadow = Shadow(color = MaterialTheme.colorScheme.surface, blurRadius = 24f)
            if (mangaTitle != null) {
                HaloText(
                    text = mangaTitle,
                    style = MaterialTheme.typography.titleMedium.copy(shadow = haloShadow),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (chapterTitle != null) {
                HaloText(
                    text = chapterTitle,
                    style = MaterialTheme.typography.bodySmall.copy(shadow = haloShadow),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
            }
        }
        ToolbarSegment(ToolbarStartShape) {
            ToolbarIconButton(
                icon = if (bookmarked) MaterialSymbols.RoundedFilled.Bookmark else MaterialSymbols.Rounded.Bookmark,
                contentDescription = stringResource(
                    if (bookmarked) MR.strings.action_remove_bookmark else MR.strings.action_bookmark,
                ),
                onClick = onToggleBookmarked,
            )
        }
        Spacer(Modifier.width(2.dp))
        var menuExpanded by remember { mutableStateOf(false) }
        ToolbarSegment(ToolbarEndShape) {
            Box {
                ToolbarIconButton(
                    icon = MaterialSymbols.Rounded.MoreVert,
                    contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                    onClick = { menuExpanded = true },
                )
                RevealDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    val close = { menuExpanded = false }
                    MenuToggleRow(
                        text = stringResource(SYMR.strings.eh_autoscroll),
                        checked = isAutoScroll,
                        enabled = isAutoScrollEnabled,
                        onClick = { onToggleAutoscroll(!isAutoScroll) },
                    )
                    MenuFrequencyRow(
                        frequency = autoScrollFrequency,
                        isValid = isAutoScrollEnabled,
                        onChange = onSetAutoScrollFrequency,
                        onHelp = { close(); onClickAutoScrollHelp() },
                    )
                    MenuHelpRow(
                        text = stringResource(SYMR.strings.eh_retry_all),
                        onClick = { close(); onClickRetryAll() },
                        onHelp = { close(); onClickRetryAllHelp() },
                    )
                    MenuHelpRow(
                        text = stringResource(SYMR.strings.eh_boost_page),
                        onClick = { close(); onClickBoostPage() },
                        onHelp = { close(); onClickBoostPageHelp() },
                    )
                    onOpenInWebView?.let { MenuHelpRow(stringResource(MR.strings.action_open_in_web_view), { close(); it() }, null) }
                    onOpenInBrowser?.let { MenuHelpRow(stringResource(MR.strings.action_open_in_browser), { close(); it() }, null) }
                    onShare?.let { MenuHelpRow(stringResource(MR.strings.action_share), { close(); it() }, null) }
                }
            }
        }
    }
}

@Composable
private fun MenuToggleRow(
    text: String,
    checked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun MenuFrequencyRow(
    frequency: String,
    isValid: Boolean,
    onChange: (String) -> Unit,
    onHelp: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            var state by remember { mutableStateOf(frequency) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.weight(1f),
            ) {
                BasicTextField(
                    value = state,
                    onValueChange = {
                        state = it
                        onChange(it)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (isValid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .widthIn(min = 96.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            Text(
                text = "?",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .clickable(onClick = onHelp)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            )
        }
        if (!isValid) {
            Text(
                text = stringResource(SYMR.strings.eh_autoscroll_freq_invalid),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun MenuHelpRow(
    text: String,
    onClick: () -> Unit,
    onHelp: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = if (onHelp != null) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (onHelp != null) {
            Spacer(Modifier.width(16.dp))
            Text(
                text = "?",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .clickable(onClick = onHelp)
                    .padding(12.dp),
            )
        }
    }
}


/**
 * Text that is drawn twice on top of itself so its shadow (the halo) is twice as strong. A single
 * Compose text shadow is too faint to separate small text from a busy page.
 */
@Composable
private fun HaloText(
    text: String,
    style: TextStyle,
    color: Color,
) {
    Box {
        repeat(2) {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Mango: the reader's own fade. It reaches as far as the other top bars (the bar plus the tail) but thins out over most
 * of that height, so no edge shows on a bright page.
 */
private fun Modifier.readerTopScrim(color: Color): Modifier = drawBehind {
    val total = size.height + StatusBarScrim.TAIL.toPx()
    val stops = Array(ReaderScrimSteps + 1) { i ->
        val y = i / ReaderScrimSteps.toFloat()
        val t = ((y - ReaderScrimHold) / (1f - ReaderScrimHold)).coerceIn(0f, 1f)
        // Slow at the start to stay dark behind the title, flat again at the end
        val p = t * sqrt(t)
        val alpha = ReaderScrimAlpha * (1f - p * p * (3f - 2f * p))
        y to color.copy(alpha = alpha)
    }
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = 0f, endY = total),
        size = Size(size.width, total),
    )
}

private const val ReaderScrimSteps = 20
private const val ReaderScrimHold = 0.3f
private const val ReaderScrimAlpha = 0.92f
