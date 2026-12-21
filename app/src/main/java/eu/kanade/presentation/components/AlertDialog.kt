package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import tachiyomi.presentation.core.components.observePress
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

// Mango -->
/**
 * Same parameters as the Material 3 AlertDialog, so it is a drop-in replacement, but drawn as the
 * DropSauce style popup (see [ExpressiveDialogCard]): very round card, accent icon, title, body and
 * the buttons in a row at the bottom.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = ExpressiveDialogShape,
    containerColor: Color = popupContainerColor(),
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    // Mango: round X button in the corner; off for confirm / checkbox popups
    showCloseButton: Boolean = true,
    // Mango: when true the confirm slot is drawn as is (for dialogs that lay out several buttons themselves)
    confirmPlain: Boolean = false,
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
                cornerAction = if (showCloseButton && title != null && dismissButton == null && // Mango: no X when there is a Cancel button
                    (properties.dismissOnBackPress || properties.dismissOnClickOutside)
                ) {
                    DialogCornerAction(
                        icon = Icons.Outlined.Close,
                        contentDescription = null,
                        onClick = onDismissRequest,
                    )
                } else {
                    null
                },
                shape = shape,
                containerColor = containerColor,
                footer = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Both buttons get the same 34dp round box (the confirm one filled), so the text sits
                        // at the same height and the pressed highlight of Cancel is as high as the OK background
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp,
                        ) {
                            if (dismissButton != null) {
                                // Mango: less rounded while pressed
                                var cancelPressed by androidx.compose.runtime.remember {
                                    androidx.compose.runtime.mutableStateOf(false)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(tachiyomi.presentation.core.components.rememberPressMorphShape(cancelPressed))
                                        .observePress { cancelPressed = it }
                                        // Barely visible background for Cancel and similar
                                        .background(
                                            androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // Natural button height centred in the 34dp box (the text keeps its centre)
                                    Box(Modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true)) {
                                        dismissButton()
                                    }
                                }
                            }
                            val scheme = androidx.compose.material3.MaterialTheme.colorScheme
                            if (confirmPlain) {
                                Box(Modifier.weight(1f)) { confirmButton() }
                                return@CompositionLocalProvider
                            }
                            androidx.compose.material3.MaterialTheme(
                                colorScheme = scheme.copy(primary = scheme.onPrimaryContainer),
                            ) {
                                var okPressed by androidx.compose.runtime.remember {
                                    androidx.compose.runtime.mutableStateOf(false)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(tachiyomi.presentation.core.components.rememberPressMorphShape(okPressed))
                                        .observePress { okPressed = it }
                                        .background(scheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true)) {
                                        confirmButton()
                                    }
                                }
                            }
                        }
                    }
                },
                body = if (text != null) {
                    { text() }
                } else {
                    null
                },
            )
        }
    }
}

/** Text button for dialogs that lay out several buttons: same 34dp round box as the normal footer, optionally filled. */
@Composable
fun DialogTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp,
    ) {
        androidx.compose.material3.MaterialTheme(
            colorScheme = if (filled) scheme.copy(primary = scheme.onPrimaryContainer) else scheme,
        ) {
            val pressSource = androidx.compose.runtime.remember {
                androidx.compose.foundation.interaction.MutableInteractionSource()
            }
            val pressShape = tachiyomi.presentation.core.components.rememberPressMorphShape(pressSource) // Mango: less rounded while held
            Box(
                modifier = modifier
                    .height(34.dp)
                    .clip(pressShape)
                    .background(if (filled) scheme.primaryContainer else scheme.onSurface.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.wrapContentHeight(Alignment.CenterVertically, unbounded = true)) {
                    androidx.compose.material3.TextButton(
                        onClick = onClick,
                        interactionSource = pressSource,
                        content = { content() },
                    )
                }
            }
        }
    }
}
// Mango <--
