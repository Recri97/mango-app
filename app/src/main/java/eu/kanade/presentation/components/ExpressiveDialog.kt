package eu.kanade.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import tachiyomi.presentation.core.components.MorphFilledTonalButton as FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import tachiyomi.presentation.core.components.pressScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// Mango -->
// Popup style taken from DropSauce / ShotenSauce (ExpressiveDialogCard): a very round card with a
// pinned header (accent icon, title, round tonal corner button), a body and a pinned footer.

private val CornerButtonSize = 46.dp
private val HeaderIconSize = 32.dp
private val CardPadding = 24.dp
private val DialogMaxWidth = 420.dp

/** Shape of the popup card: concentric with the round corner button. */
val ExpressiveDialogShape: Shape = RoundedCornerShape(CornerButtonSize / 2 + CardPadding)

class DialogCornerAction(
    val icon: ImageVector,
    val contentDescription: String?,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** The popup card itself, without a window. Use [ExpressiveDialog] to show it in a dialog. */
@Composable
fun ExpressiveDialogCard(
    title: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    cornerAction: DialogCornerAction? = null,
    shape: Shape = ExpressiveDialogShape,
    containerColor: androidx.compose.ui.graphics.Color = popupContainerColor(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    body: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = DialogMaxWidth)
            .border(popupBorder(), shape),
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            if (title != null || icon != null || cornerAction != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = CornerButtonSize),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colors.primary) {
                            Box(modifier = Modifier.size(HeaderIconSize), contentAlignment = Alignment.Center) {
                                icon()
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (title != null) {
                            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colors.onSurface) {
                                androidx.compose.material3.ProvideTextStyle(
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 23.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight(550), // Mango: same as the title bars
                                        lineHeightStyle = LineHeightStyle(
                                            LineHeightStyle.Alignment.Center,
                                            LineHeightStyle.Trim.None,
                                        ),
                                    ),
                                ) { title() }
                            }
                        }
                    }
                    if (cornerAction != null) {
                        Spacer(Modifier.width(12.dp))
                        // Mango: gets a little bigger while held (like DropSauce)
                        val cornerSource = remember { MutableInteractionSource() }
                        val cornerPressed by cornerSource.collectIsPressedAsState()
                        FilledTonalIconButton(
                            onClick = cornerAction.onClick,
                            enabled = cornerAction.enabled,
                            shape = CircleShape,
                            interactionSource = cornerSource,
                            modifier = Modifier
                                .size(CornerButtonSize)
                                .pressScale(cornerPressed),
                        ) {
                            Icon(
                                imageVector = cornerAction.icon,
                                contentDescription = cornerAction.contentDescription,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            if (body != null) {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides colors.onSurfaceVariant,
                    ) {
                        androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                            // Mango: rounded pressed overlay on clickable rows in the dialog
                            ProvideRoundedPopupIndication { body() }
                        }
                    }
                }
            }
            if (footer != null) {
                Spacer(Modifier.height(20.dp))
                footer()
            }
        }
    }
}


/** [ExpressiveDialogCard] shown in its own window. */
@Composable
fun ExpressiveDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    cornerAction: DialogCornerAction? = null,
    properties: DialogProperties = DialogProperties(),
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    body: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            ExpressiveDialogCard(
                title = title,
                modifier = modifier,
                icon = icon,
                cornerAction = cornerAction,
                footer = footer,
                body = body,
            )
        }
    }
}

/** Full-width tonal pill button for the footer of the popup (like "Manage" in DropSauce). */
@Composable
fun ExpressivePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    // Mango: less rounded while held
    val pressSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    FilledTonalButton(
        onClick = onClick,
        interactionSource = pressSource,
        shape = tachiyomi.presentation.core.components.rememberPressMorphShape(pressSource),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Rounded option rows of a popup: first/last row 16dp outer corners, 4dp inner, 2dp gap. */
@Composable
fun DialogOptionRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val outer = 16.dp
    val inner = 4.dp
    val shape = RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 0) outer else inner,
        bottomStart = if (index >= count - 1) outer else inner,
        bottomEnd = if (index >= count - 1) outer else inner,
    )
    Row(
        modifier = modifier
            .padding(top = if (index > 0) 2.dp else 0.dp)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** [DialogOptionRow] with the rounded checkbox and a label (accent colour while checked). */
@Composable
fun DialogCheckboxRow(
    index: Int,
    count: Int,
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DialogOptionRow(index = index, count = count, modifier = modifier, onClick = onClick) {
        RoundedCheckbox(
            state = if (checked) RoundedCheckboxState.Checked else RoundedCheckboxState.Unchecked,
        )
        Text(
            text = label,
            modifier = Modifier.padding(start = 12.dp),
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
// Mango <--
