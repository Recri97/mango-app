package eu.kanade.presentation.manga.components

import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MergeType
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Tune
import eu.kanade.presentation.components.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import eu.kanade.presentation.components.RevealDropdownMenu
import eu.kanade.presentation.components.SelectionTopBar
import eu.kanade.presentation.components.floatingBorder
import eu.kanade.presentation.components.toolbarButtonColor
import eu.kanade.presentation.components.toolbarButtonContentColor
import eu.kanade.presentation.components.toolbarFadeColor
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.DownloadDropdownMenu
import eu.kanade.presentation.manga.DownloadAction
import eu.kanade.tachiyomi.ui.browse.source.browse.BrowseSourceScreen
import eu.kanade.tachiyomi.ui.browse.source.feed.SourceFeedScreen
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.util.system.isDebugBuildType
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun MangaToolbar(
    title: String,
    // Mango: chapter search replaces the filter button (null = search closed)
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    navigateUp: () -> Unit,
    onClickShare: (() -> Unit)?,
    onClickDownload: ((DownloadAction) -> Unit)?,
    onClickEditCategory: (() -> Unit)?,
    onClickRefresh: () -> Unit,
    onClickMigrate: (() -> Unit)?,
    onClickEditNotes: () -> Unit,
    // SY -->
    onClickEditInfo: (() -> Unit)?,
    // KMK -->
    onClickRelatedMangas: (() -> Unit)?,
    onClickSourceSettings: (() -> Unit)?,
    onClearManga: () -> Unit,
    onOpenMangaFolder: (() -> Unit)?,
    // KMK <--
    onClickRecommend: (() -> Unit)?,
    onClickMerge: (() -> Unit)?,
    onClickMergedSettings: (() -> Unit)?,
    // SY <--

    // For action mode
    actionModeCounter: Int,
    onCancelActionMode: () -> Unit,
    onSelectAll: () -> Unit,
    onInvertSelection: () -> Unit,

    titleAlphaProvider: () -> Float,
    backgroundAlphaProvider: () -> Float,
    // KMK -->
    onPaletteScreenClick: () -> Unit,
    // KMK <--
    modifier: Modifier = Modifier,
) {
    // KMK -->
    val navigator = LocalNavigator.current
    fun onHomeClicked() = navigator?.popUntil { screen ->
        screen is SourceFeedScreen || screen is BrowseSourceScreen
    }
    val isHomeEnabled = Injekt.get<UiPreferences>().showHomeOnRelatedMangas.get()
    // KMK <--

    val isActionMode = actionModeCounter > 0
    if (isActionMode) {
        SelectionTopBar(
            count = actionModeCounter,
            onCancel = onCancelActionMode,
            onSelectAll = onSelectAll,
            onInvertSelection = onInvertSelection,
            modifier = modifier,
        )
        return
    }

    // Mango: grouped with dividers. Refresh (pull to refresh) and Edit categories (category button) are
    // not in the menu any more.
    val overflowGroups = buildList<List<OverflowEntry>> {
        add(
            buildList {
                if (onClickMigrate != null) {
                    add(OverflowEntry(stringResource(MR.strings.action_migrate), onClickMigrate, icon = Icons.Outlined.SwapHoriz))
                }
                if (onClickShare != null) {
                    add(OverflowEntry(stringResource(MR.strings.action_share), onClickShare, icon = Icons.Outlined.Share))
                }
                add(OverflowEntry(stringResource(MR.strings.action_notes), onClickEditNotes, icon = Icons.Outlined.EditNote))
            },
        )
        add(
            buildList {
                // SY -->
                if (onClickMerge != null) {
                    add(OverflowEntry(stringResource(SYMR.strings.merge), onClickMerge, icon = Icons.Outlined.MergeType))
                }
                if (onClickEditInfo != null) {
                    add(OverflowEntry(stringResource(SYMR.strings.action_edit_info), onClickEditInfo, icon = Icons.Outlined.Edit))
                }
                if (onClickMergedSettings != null) {
                    add(OverflowEntry(stringResource(SYMR.strings.merge_settings), onClickMergedSettings, icon = Icons.Outlined.Settings))
                }
                // SY <--
            },
        )
        add(
            buildList {
                // KMK -->
                if (onClickRelatedMangas != null) {
                    add(OverflowEntry(stringResource(KMR.strings.pref_source_related_mangas), onClickRelatedMangas, icon = Icons.Outlined.Lightbulb))
                }
                // KMK <--
                if (onClickRecommend != null) {
                    add(OverflowEntry(stringResource(SYMR.strings.az_recommends), onClickRecommend, icon = Icons.Outlined.ThumbUp))
                }
            },
        )
        add(
            buildList {
                // KMK -->
                if (onOpenMangaFolder != null) {
                    add(OverflowEntry(stringResource(KMR.strings.action_open_folder), onOpenMangaFolder, icon = Icons.Outlined.FolderOpen))
                }
                if (onClickSourceSettings != null) {
                    add(OverflowEntry(stringResource(MR.strings.source_settings), onClickSourceSettings, icon = Icons.Outlined.Tune))
                }
                if (isDebugBuildType) {
                    add(OverflowEntry("Colors Palette", onPaletteScreenClick, icon = Icons.Outlined.Palette))
                }
                // KMK <--
            },
        )
        add(listOf(OverflowEntry(stringResource(KMR.strings.action_clear_manga), onClearManga, destructive = true, icon = Icons.Outlined.Delete)))
    }.filter { it.isNotEmpty() }

    val goHome: (() -> Boolean?)? = { onHomeClicked() }.takeIf {
        isHomeEnabled &&
            navigator != null &&
            (
                navigator.size >= 5 ||
                    (navigator.size >= 2 && navigator.items[navigator.size - 2] is MangaScreen)
                )
    }
    val isSearching = searchQuery != null
    BackHandler(enabled = isSearching) { onSearchQueryChange(null) }
    val fadeColor = toolbarFadeColor()
    // Mango: same title style as the reader top bar, on two lines
    val titleStyle = MaterialTheme.typography.titleMedium
    var downloadExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Mango: same gradient as the Settings top bar (strong over the status bar + toolbar, then a 56dp tail),
            // shown once the page is scrolled.
            .drawBehind {
                val alpha = backgroundAlphaProvider()
                if (alpha <= 0.001f) return@drawBehind
                val h = size.height
                val c = fadeColor.copy(alpha = fadeColor.alpha * alpha)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to c,
                            0.8f to c.copy(alpha = c.alpha * 0.96f),
                            1.0f to c.copy(alpha = c.alpha * 0.80f),
                        ),
                        startY = 0f,
                        endY = h,
                    ),
                    size = Size(size.width, h),
                )
                val tail = eu.kanade.presentation.components.StatusBarScrim.TAIL.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(c.copy(alpha = c.alpha * 0.80f), Color.Transparent),
                        startY = h,
                        endY = h + tail,
                    ),
                    topLeft = Offset(0f, h),
                    size = Size(size.width, tail),
                )
            }
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = toolbarButtonColor(),
            contentColor = toolbarButtonContentColor(),
            border = floatingBorder(),
        ) {
            MangaActionIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(MR.strings.action_bar_up_description),
                onClick = { if (isSearching) onSearchQueryChange(null) else navigateUp() },
            )
        }
        if (goHome != null) {
            Spacer(Modifier.width(6.dp))
            Surface(
            shape = CircleShape,
            color = toolbarButtonColor(),
            contentColor = toolbarButtonContentColor(),
            border = floatingBorder(),
        ) {
                MangaActionIconButton(
                    icon = Icons.Filled.Home,
                    contentDescription = null,
                    onClick = { goHome.invoke() },
                )
            }
        }
        val progress = animateFloatAsState(
            targetValue = if (isSearching) 1f else 0f,
            animationSpec = tween(320, easing = FastOutSlowInEasing),
            label = "mangaSearch",
        )
        Box(
            modifier = Modifier
                .weight(1f)
                // Gap between the back button and the search pill
                .padding(start = 6.dp)
                .height(MangaActionButtonSize),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = title,
                style = titleStyle,
                // Mango: no own weight, so it is the same as the title of the reader top bar (titleMedium)
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 6.dp, end = MangaActionButtonSize)
                    .graphicsLayer { alpha = titleAlphaProvider() * (1f - progress.value) },
            )
            MangaSearchPill(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                progress = progress,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .layout { measurable, constraints ->
                        val collapsed = MangaActionButtonSize.roundToPx()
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

        val hasDownload = onClickDownload != null
        if (hasDownload) {
            Spacer(Modifier.width(2.dp))
            Box {
                MangaActionSegment(shape = MangaSegmentMiddleShape) {
                    MangaActionIconButton(
                        icon = Icons.Outlined.Download,
                        contentDescription = stringResource(MR.strings.manga_download),
                        onClick = { downloadExpanded = !downloadExpanded },
                    )
                }
                DownloadDropdownMenu(
                    expanded = downloadExpanded,
                    onDismissRequest = { downloadExpanded = false },
                    onDownloadClicked = { onClickDownload?.invoke(it) },
                )
            }
        }
        var overflowExpanded by remember { mutableStateOf(false) }
        Spacer(Modifier.width(2.dp))
        MangaActionSegment(shape = MangaSegmentEndShape) {
            Box {
                MangaActionIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(MR.strings.action_menu_overflow_description),
                    onClick = { overflowExpanded = true },
                )
                RevealDropdownMenu(
                    expanded = overflowExpanded,
                    onDismissRequest = { overflowExpanded = false },
                ) {
                    overflowGroups.forEachIndexed { groupIndex, group ->
                        if (groupIndex > 0) {
                            androidx.compose.material3.HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        group.forEach { entry ->
                            DropdownMenuItem(
                                modifier = Modifier.height(40.dp), // Mango: tighter rows
                                leadingIcon = entry.icon?.let { icon ->
                                    {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = if (entry.destructive) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                },
                                text = {
                                    Text(
                                        text = entry.title,
                                        color = if (entry.destructive) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            androidx.compose.ui.graphics.Color.Unspecified
                                        },
                                    )
                                },
                                onClick = {
                                    overflowExpanded = false
                                    entry.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val MangaActionButtonSize = 44.dp
private val MangaActionIconSize = 22.dp
private val MangaSegmentStartShape = RoundedCornerShape(
    topStart = 22.dp,
    bottomStart = 22.dp,
    topEnd = 6.dp,
    bottomEnd = 6.dp,
)
private val MangaSegmentMiddleShape = RoundedCornerShape(6.dp)
private val MangaSegmentEndShape = RoundedCornerShape(
    topStart = 6.dp,
    bottomStart = 6.dp,
    topEnd = 22.dp,
    bottomEnd = 22.dp,
)

@Composable
private fun MangaActionIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = toolbarButtonContentColor(),
) {
    Box(
        modifier = Modifier
            .size(MangaActionButtonSize)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(MangaActionIconSize),
        )
    }
}

@Composable
private fun MangaActionSegment(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
        content = content,
    )
}

@Composable
private fun MangaSearchPill(
    query: String?,
    onQueryChange: (String?) -> Unit,
    progress: State<Float>,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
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
        fontSize = 15.sp,
    )
    Surface(
        modifier = modifier.height(MangaActionButtonSize),
        shape = MangaSegmentStartShape,
        color = toolbarButtonColor(),
        contentColor = toolbarButtonContentColor(),
        border = floatingBorder(),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MangaActionIconButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(MR.strings.action_search),
                onClick = { if (query == null) onQueryChange("") },
            )
            if (query != null) {
                BasicTextField(
                    value = query,
                    onValueChange = { onQueryChange(it) },
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = ((progress.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                        .focusRequester(focusRequester),
                    textStyle = textStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { hideKeyboard() }),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(KMR.strings.action_search_chapters),
                                    style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    MangaActionIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = stringResource(MR.strings.action_reset),
                        onClick = { onQueryChange("") },
                    )
                }
            }
        }
    }
}

private class OverflowEntry(
    val title: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    // Mango: icon shown at the left of the row
    val icon: ImageVector? = null,
)
