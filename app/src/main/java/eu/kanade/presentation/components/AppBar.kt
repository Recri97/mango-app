package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Spacer
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults.rememberTooltipPositionProvider
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.secondaryItemAlpha

const val SEARCH_DEBOUNCE_MILLIS = 250L

@Composable
fun AppBar(
    title: String?,

    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Text
    subtitle: String? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    actionModeCounter: Int = 0,
    onCancelActionMode: () -> Unit = {},
    actionModeActions: @Composable RowScope.() -> Unit = {},

    scrollBehavior: TopAppBarScrollBehavior? = null,
    // Mango: replaces the title text (merged Recents tab shows its switch here)
    titleOverride: (@Composable () -> Unit)? = null,
    // Mango: own 0..1 progress of the soft tail under the bar (see the titleContent overload)
    tailProgressOverride: (() -> Float)? = null,
    // Mango: title like the one of the manga detail / reader (smaller, titleMedium)
    compactTitle: Boolean = false,
) {
    val isActionMode by remember(actionModeCounter) {
        derivedStateOf { actionModeCounter > 0 }
    }

    AppBar(
        modifier = modifier,
        backgroundColor = backgroundColor,
        titleContent = {
            if (isActionMode) {
                AppBarTitle(actionModeCounter.toString())
            } else if (titleOverride != null) {
                titleOverride()
            } else {
                AppBarTitle(title, subtitle = subtitle, compact = compactTitle)
            }
        },
        navigateUp = navigateUp,
        navigationIcon = navigationIcon,
        actions = {
            if (isActionMode) {
                actionModeActions()
            } else {
                actions()
            }
        },
        isActionMode = isActionMode,
        onCancelActionMode = onCancelActionMode,
        scrollBehavior = scrollBehavior,
        tailProgressOverride = tailProgressOverride,
    )
}

@Composable
fun AppBar(
    // Title
    titleContent: @Composable () -> Unit,

    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    // Up button
    navigateUp: (() -> Unit)? = null,
    navigationIcon: ImageVector? = null,
    // Menu
    actions: @Composable RowScope.() -> Unit = {},
    // Action mode
    isActionMode: Boolean = false,
    onCancelActionMode: () -> Unit = {},

    // KMK -->
    goHome: (() -> Boolean?)? = null,
    joinStart: Boolean = false,
    // KMK <--

    scrollBehavior: TopAppBarScrollBehavior? = null,
    // Mango: own 0..1 progress of the soft tail, for lists where the scroll offset alone does not say
    // whether content went under the bar (default: taken from the scroll behavior)
    tailProgressOverride: (() -> Float)? = null,
) {
    val fade = toolbarFadeColor()
    // Transparent bar with a soft gradient behind it (unless a colour was asked for explicitly).
    val barColor = backgroundColor ?: Color.Transparent
    // Mango: the soft tail under the bar only shows once the content scrolled under it
    val tailProgress = tailProgressOverride ?: rememberScrollFade(scrollBehavior)
    Column(
        modifier = if (backgroundColor == null && LocalToolbarGradient.current) {
            modifier.topBarGradient(fade, tailProgress = tailProgress)
        } else {
            modifier
        },
    ) {
        TopAppBar(
            navigationIcon = {
                Row(
                    modifier = Modifier.padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActionMode) {
                        ToolbarCircle {
                            ToolbarIconButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = stringResource(MR.strings.action_cancel),
                                onClick = onCancelActionMode,
                            )
                        }
                    } else {
                        // Keep the last handler so the button can animate out after it is removed.
                        val lastUp = remember { arrayOfNulls<() -> Unit>(1) }
                        if (navigateUp != null) lastUp[0] = navigateUp
                        AnimatedVisibility(
                            visible = navigateUp != null,
                            enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                            exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
                        ) {
                            ToolbarCircle {
                                ToolbarIconButton(
                                    icon = navigationIcon ?: Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(MR.strings.action_bar_up_description),
                                    onClick = { lastUp[0]?.invoke() },
                                )
                            }
                        }
                        // KMK -->
                        goHome?.let {
                            Spacer(Modifier.width(6.dp))
                            ToolbarCircle {
                                ToolbarIconButton(
                                    icon = Icons.Filled.Home,
                                    contentDescription = null,
                                    onClick = { it.invoke() },
                                )
                            }
                        }
                        // KMK <--
                    }
                }
            },
            // KMK: breathing room between the back button and the title
            title = { Box(modifier = Modifier.padding(start = 8.dp)) { titleContent() } },
            actions = {
                val scope = this
                Row(modifier = Modifier.padding(end = 8.dp)) {
                    // Plain IconButtons are 48dp; keep every toolbar circle at the back button's size.
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalMinimumInteractiveComponentSize provides ToolbarButtonSize,
                    ) {
                        ToolbarActionGroup(joinStart = joinStart) { scope.actions() }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = barColor,
                scrolledContainerColor = barColor,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}

@Composable
fun AppBarTitle(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    // Mango: same size and weight as the title of the manga detail and the reader
    compact: Boolean = false,
) {
    Column(modifier = modifier) {
        title?.let {
            if (compact) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = it,
                    fontWeight = FontWeight(550), // Mango: title bar medium
                    fontSize = 28.sp, // Mango: bigger title
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        subtitle?.let {
            Text(
                text = it,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(
                    repeatDelayMillis = 2_000,
                ),
            )
        }
    }
}

@Composable
fun AppBarActions(
    actions: ImmutableList<AppBar.AppBarAction>,
) {
    var showMenu by remember { mutableStateOf(false) }

    actions.filterIsInstance<AppBar.Action>().map {
        TooltipBox(
            positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = {
                PlainTooltip {
                    Text(it.title)
                }
            },
            state = rememberTooltipState(),
            focusable = false,
        ) {
            ToolbarIconButton(
                icon = it.icon,
                contentDescription = it.title,
                onClick = it.onClick,
                tint = it.iconTint ?: toolbarButtonContentColor(),
                enabled = it.enabled,
            )
        }
    }

    // KMK -->
    actions.filterIsInstance<AppBar.ActionCompose>().map {
        TooltipBox(
            positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = {
                PlainTooltip {
                    Text(it.title)
                }
            },
            state = rememberTooltipState(),
        ) {
            Box(
                modifier = Modifier.size(ToolbarButtonSize),
                contentAlignment = Alignment.Center,
            ) {
                it.content()
            }
        }
    }
    // KMK <--

    val overflowActions = actions.filterIsInstance<AppBar.OverflowAction>()
    if (overflowActions.isNotEmpty()) {
        Box {
            TooltipBox(
                positionProvider = rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = {
                    PlainTooltip {
                        Text(stringResource(MR.strings.action_menu_overflow_description))
                    }
                },
                state = rememberTooltipState(),
                focusable = false,
            ) {
                ToolbarIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                    onClick = { showMenu = !showMenu },
                )
            }

            RevealDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
            ) {
                overflowActions.map {
                    DropdownMenuItem(
                        onClick = {
                            it.onClick()
                            showMenu = false
                        },
                        text = { Text(it.title, fontWeight = FontWeight.Normal) },
                        // Mango -->
                        leadingIcon = it.icon?.let { icon ->
                            {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        // Mango <--
                    )
                }
            }
        }
    }
}

/**
 * @param searchEnabled Set to false if you don't want to show search action.
 * @param searchQuery If null, use normal toolbar.
 * @param placeholderText If null, [MR.strings.action_search_hint] is used.
 */
@Composable
fun SearchToolbar(
    searchQuery: String?,
    onChangeSearchQuery: (String?) -> Unit,
    modifier: Modifier = Modifier,
    titleContent: @Composable () -> Unit = {},
    navigateUp: (() -> Unit)? = null,
    searchEnabled: Boolean = true,
    placeholderText: String? = null,
    onSearch: (String) -> Unit = {},
    onClickCloseSearch: () -> Unit = { onChangeSearchQuery(null) },
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    // KMK -->
    // The state-based BasicTextField doesn't take a VisualTransformation (no caller used it).
    // visualTransformation: VisualTransformation = VisualTransformation.None,
    // KMK <--
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val focusRequester = remember { FocusRequester() }
    // KMK -->
    // State-based text field so the cursor/selection handles can be dragged
    val textFieldState = rememberSearchTextFieldState(
        query = searchQuery,
        onQueryChange = onChangeSearchQuery,
    )
    // KMK <--

    AppBar(
        modifier = modifier,
        titleContent = {
            // State only read in layout/draw lambdas, so the animation doesn't recompose the toolbar
            val progress = animateFloatAsState(
                targetValue = if (searchQuery != null) 1f else 0f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                label = "searchProgress",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToolbarButtonSize),
                contentAlignment = Alignment.CenterStart,
            ) {
                val titleVisible by remember { derivedStateOf { progress.value < 1f } }
                if (titleVisible) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer { alpha = 1f - progress.value }
                            .padding(end = ToolbarButtonSize + 4.dp),
                    ) { titleContent() }
                }
                if (searchEnabled) {
                    val keyboardController = LocalSoftwareKeyboardController.current
                    val focusManager = LocalFocusManager.current
                    // KMK -->
                    val inputModeManager = LocalInputModeManager.current
                    // KMK <--
                    val searchAndClearFocus: () -> Unit = f@{
                        // KMK -->
                        val currentQuery = textFieldState.text.toString()
                        if (currentQuery.isBlank()) return@f
                        // Make sure the latest text reached the caller before searching
                        if (currentQuery != searchQuery) onChangeSearchQuery(currentQuery)
                        onSearch(currentQuery)
                        // KMK <--
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        // KMK -->
                        // Only a hardware Enter leaves focus on the back button after clearFocus; in touch
                        // mode moveFocus would land on this field and re-open the soft keyboard.
                        if (inputModeManager.inputMode == InputMode.Keyboard) {
                            // KMK <--
                            focusManager.moveFocus(FocusDirection.Next)
                            // KMK -->
                        }
                        // KMK <--
                    }
                    // Open the keyboard once the field has finished growing
                    LaunchedEffect(searchQuery != null) {
                        if (searchQuery != null && searchQuery.isEmpty()) {
                            snapshotFlow { progress.value }.first { it >= 0.98f }
                            runCatching { focusRequester.requestFocus() }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 1.5.dp)
                            .layout { measurable, constraints ->
                                val collapsed = ToolbarButtonSize.roundToPx()
                                val width = androidx.compose.ui.util.lerp(
                                    collapsed,
                                    constraints.maxWidth.coerceAtLeast(collapsed),
                                    progress.value,
                                )
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = width, maxWidth = width),
                                )
                                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                            }
                            .height(ToolbarButtonSize),
                        shape = RoundedCornerShape(
                            topStart = 22.dp,
                            bottomStart = 22.dp,
                            topEnd = 6.dp,
                            bottomEnd = 6.dp,
                        ),
                        color = toolbarButtonColor(),
                        contentColor = toolbarButtonContentColor(),
                        border = floatingBorder(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ToolbarIconButton(
                                icon = Icons.Outlined.Search,
                                contentDescription = stringResource(MR.strings.action_search),
                                onClick = { if (searchQuery == null) onChangeSearchQuery("") },
                            )
                            val showField by remember { derivedStateOf { progress.value > 0.02f } }
                            if (showField) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer { alpha = ((progress.value - 0.4f) / 0.6f).coerceIn(0f, 1f) },
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    // KMK -->
                                    // State-based text field so the cursor/selection handles can be dragged
                                    BasicTextField(
                                        state = textFieldState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .runOnEnterKeyPressed(action = searchAndClearFocus)
                                            .clearFocusOnSoftKeyboardHide(),
                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                            color = MaterialTheme.colorScheme.onBackground,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 17.sp,
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        onKeyboardAction = { searchAndClearFocus() },
                                        lineLimits = TextFieldLineLimits.SingleLine,
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                        interactionSource = interactionSource,
                                    )
                                    // KMK <--
                                    if (textFieldState.text.isEmpty()) {
                                        Text(
                                            modifier = Modifier.secondaryItemAlpha(),
                                            text = (placeholderText ?: stringResource(MR.strings.action_search_hint)),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Normal,
                                            ),
                                        )
                                    }
                                }
                                if (textFieldState.text.isNotEmpty()) {
                                    ToolbarIconButton(
                                        icon = Icons.Outlined.Close,
                                        contentDescription = stringResource(MR.strings.action_reset),
                                        onClick = {
                                            // KMK -->
                                            // Clear the field right away instead of waiting for the query to come back
                                            textFieldState.clearText()
                                            // KMK <--
                                            onChangeSearchQuery("")
                                            focusRequester.requestFocus()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        navigateUp = if (searchQuery == null) navigateUp else onClickCloseSearch,
        actions = {
            key("actions") { actions() }
        },
        isActionMode = false,
        joinStart = searchEnabled,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun UpIcon(
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
) {
    val icon = navigationIcon
        ?: Icons.AutoMirrored.Outlined.ArrowBack
    Icon(
        imageVector = icon,
        contentDescription = stringResource(MR.strings.action_bar_up_description),
        modifier = modifier,
    )
}

sealed interface AppBar {
    sealed interface AppBarAction

    data class Action(
        val title: String,
        val icon: ImageVector,
        val iconTint: Color? = null,
        val onClick: () -> Unit,
        val enabled: Boolean = true,
    ) : AppBarAction

    // KMK -->
    data class ActionCompose(
        val title: String,
        val content: @Composable () -> Unit,
    ) : AppBarAction
    // KMK <--

    data class OverflowAction(
        val title: String,
        val onClick: () -> Unit,
        // Mango: optional leading icon
        val icon: ImageVector? = null,
    ) : AppBarAction
}

