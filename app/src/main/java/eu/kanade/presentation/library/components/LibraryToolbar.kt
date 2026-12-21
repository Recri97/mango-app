package eu.kanade.presentation.library.components

import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import kotlinx.coroutines.flow.first
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.RevealDropdownMenu
import eu.kanade.presentation.components.SelectionTopBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.floatingBorder
import eu.kanade.presentation.components.toolbarButtonColor
import eu.kanade.presentation.components.toolbarButtonContentColor
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active
import tachiyomi.presentation.core.util.clearFocusOnSoftKeyboardHide
import tachiyomi.presentation.core.util.runOnEnterKeyPressed
import tachiyomi.presentation.core.util.secondaryItemAlpha

private val ActionSegmentStartShape = RoundedCornerShape(
    topStart = 22.dp,
    bottomStart = 22.dp,
    topEnd = 6.dp,
    bottomEnd = 6.dp,
)
private val ActionButtonSize = 44.dp
private val ActionIconSize = 22.dp
private val ActionSegmentMiddleShape = RoundedCornerShape(6.dp)
private val ActionSegmentEndShape = RoundedCornerShape(
    topStart = 6.dp,
    bottomStart = 6.dp,
    topEnd = 22.dp,
    bottomEnd = 22.dp,
)

@Composable
fun LibraryToolbar(
    hasActiveFilters: Boolean,
    selectedCount: Int,
    title: LibraryToolbarTitle,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
    onClickFilter: () -> Unit,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickOpenRandomManga: () -> Unit,
    onClickSyncNow: () -> Unit,
    // SY -->
    onClickSyncExh: (() -> Unit)?,
    isSyncEnabled: Boolean,
    // SY <--
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
    onInvalidateDownloadCache: (Context) -> Unit,
) = when {
    selectedCount > 0 -> LibrarySelectionToolbar(
        selectedCount = selectedCount,
        onClickUnselectAll = onClickUnselectAll,
        onClickSelectAll = onClickSelectAll,
        onClickInvertSelection = onClickInvertSelection,
    )
    else -> LibraryRegularToolbar(
        title = title,
        hasFilters = hasActiveFilters,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onClickFilter = onClickFilter,
        onClickRefresh = onClickRefresh,
        onClickGlobalUpdate = onClickGlobalUpdate,
        onClickOpenRandomManga = onClickOpenRandomManga,
        onClickSyncNow = onClickSyncNow,
        // SY -->
        onClickSyncExh = onClickSyncExh,
        isSyncEnabled = isSyncEnabled,
        // SY <--
        scrollBehavior = scrollBehavior,
        onInvalidateDownloadCache = onInvalidateDownloadCache,
    )
}

@Composable
private fun LibraryRegularToolbar(
    title: LibraryToolbarTitle,
    hasFilters: Boolean,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onClickFilter: () -> Unit,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickOpenRandomManga: () -> Unit,
    onClickSyncNow: () -> Unit,
    // SY -->
    onClickSyncExh: (() -> Unit)?,
    isSyncEnabled: Boolean,
    // SY <--
    scrollBehavior: TopAppBarScrollBehavior?,
    onInvalidateDownloadCache: (Context) -> Unit,
) {
    val context = LocalContext.current
    val isSearching = searchQuery != null
    // Kept as State and only read in layout/draw lambdas, so the animation never recomposes the toolbar
    val progress = animateFloatAsState(
        targetValue = if (isSearching) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "librarySearchExpand",
    )
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val filterTint = if (hasFilters) MaterialTheme.colorScheme.active else toolbarButtonContentColor()
    val overflowItems = buildList<Triple<String, ImageVector, () -> Unit>> {
        add(Triple(stringResource(MR.strings.action_update_library), Icons.Outlined.Refresh, onClickGlobalUpdate))
        add(Triple(stringResource(MR.strings.action_update_category), Icons.Outlined.Sync, onClickRefresh))
        add(Triple(stringResource(MR.strings.action_open_random_manga), Icons.Outlined.Shuffle, onClickOpenRandomManga))
        add(Triple(stringResource(MR.strings.pref_invalidate_download_cache), Icons.Outlined.Storage, { onInvalidateDownloadCache(context) }))
        // SY -->
        if (onClickSyncExh != null) {
            add(Triple(stringResource(SYMR.strings.sync_favorites), Icons.Outlined.Favorite, onClickSyncExh))
        }
        if (isSyncEnabled) {
            add(Triple(stringResource(SYMR.strings.sync_library), Icons.Outlined.CloudSync, onClickSyncNow))
        }
        // SY <--
    }

    AppBar(
        titleContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = isSearching,
                    enter = expandHorizontally(tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
                        fadeIn(tween(durationMillis = 220)),
                    exit = shrinkHorizontally(tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
                        fadeOut(tween(durationMillis = 160)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = toolbarButtonColor(),
                            contentColor = toolbarButtonContentColor(),
                            border = floatingBorder(),
                        ) {
                            ActionIconButton(
                                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(MR.strings.action_cancel),
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onSearchQueryChange(null)
                                },
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(ActionButtonSize),
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(end = 48.dp)
                            .graphicsLayer { alpha = 1f - progress.value },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title.text,
                            fontWeight = androidx.compose.ui.text.font.FontWeight(550), // Mango
                            fontSize = 28.sp, // Mango: bigger title
                            maxLines = 1,
                            modifier = Modifier.weight(1f, false),
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (title.numberOfManga != null) {
                            // Mango: count badge as in the M3 version, round like the category chips' count
                            Box(
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .height(28.dp)
                                    .background(
                                        MaterialTheme.colorScheme.secondaryContainer,
                                        androidx.compose.foundation.shape.CircleShape,
                                    )
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${title.numberOfManga}",
                                    fontSize = 13.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    // The search segment grows to the left until it covers the whole title area.
                    LibrarySearchPill(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        progress = progress,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            // Width follows the animation in the layout phase only
                            .layout { measurable, constraints ->
                                val collapsed = ActionButtonSize.roundToPx()
                                val width = androidx.compose.ui.util.lerp(
                                    collapsed,
                                    constraints.maxWidth.coerceAtLeast(collapsed),
                                    progress.value,
                                )
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = width, maxWidth = width),
                                )
                                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                            },
                    )
                }

                ActionSegment(shape = ActionSegmentMiddleShape) {
                    ActionIconButton(
                        icon = Icons.Outlined.FilterList,
                        contentDescription = stringResource(MR.strings.action_filter),
                        tint = filterTint,
                        onClick = onClickFilter,
                    )
                }
                ActionSegment(shape = ActionSegmentEndShape) {
                    OverflowMenuButton(items = overflowItems)
                }
            }
        },
        scrollBehavior = scrollBehavior,
        gradientAlpha = 0.88f,
    )
}

/**
 * Search segment of the action group. Idle it is just the search icon; while searching it is
 * stretched by the caller and shows the text field.
 */
@Composable
private fun LibrarySearchPill(
    query: String?,
    onQueryChange: (String?) -> Unit,
    progress: State<Float>,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    // Open the keyboard once the pill has finished growing, so the IME doesn't fight the animation
    val wantsKeyboard = query != null
    LaunchedEffect(wantsKeyboard) {
        if (wantsKeyboard && query?.isEmpty() == true) {
            snapshotFlow { progress.value }.first { it >= 0.98f }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hideKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    val textStyle = MaterialTheme.typography.titleMedium.copy(
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
    )

    Surface(
        modifier = modifier.height(ActionButtonSize),
        shape = ActionSegmentStartShape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionIconButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(MR.strings.action_search),
                onClick = { if (query == null) onQueryChange("") },
            )
            if (query != null) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = ((progress.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                        .focusRequester(focusRequester)
                        .runOnEnterKeyPressed(action = hideKeyboard)
                        .clearFocusOnSoftKeyboardHide(),
                    textStyle = textStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { hideKeyboard() }),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(MR.strings.action_search_hint),
                                    modifier = Modifier.secondaryItemAlpha(),
                                    style = textStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    ActionIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = stringResource(MR.strings.action_reset),
                        onClick = { onQueryChange("") },
                    )
                }
            }
        }
    }
}

/**
 * Compact round icon button used by the toolbar's action group.
 */
@Composable
private fun ActionIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = toolbarButtonContentColor(),
) {
    Box(
        modifier = modifier
            .size(ActionButtonSize)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(ActionIconSize),
        )
    }
}

@Composable
private fun OverflowMenuButton(items: List<Triple<String, ImageVector, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ActionIconButton(
            icon = Icons.Outlined.MoreVert,
            contentDescription = stringResource(MR.strings.action_menu_overflow_description),
            onClick = { expanded = true },
        )
        RevealDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            items.forEach { (title, icon, onClick) ->
                DropdownMenuItem(
                    text = { Text(text = title) },
                    leadingIcon = { eu.kanade.presentation.components.MenuItemIcon(icon) }, // Mango
                    onClick = {
                        expanded = false
                        onClick()
                    },
                )
            }
        }
    }
}

/**
 * One rounded segment of the toolbar's action group (search / filter / more).
 */
@Composable
private fun ActionSegment(
    shape: Shape,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = shape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
        content = content,
    )
}

@Composable
private fun LibrarySelectionToolbar(
    selectedCount: Int,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
) {
    SelectionTopBar(
        count = selectedCount,
        onCancel = onClickUnselectAll,
        onSelectAll = onClickSelectAll,
        onInvertSelection = onClickInvertSelection,
    )
}

@Immutable
data class LibraryToolbarTitle(
    val text: String,
    val numberOfManga: Int? = null,
)
