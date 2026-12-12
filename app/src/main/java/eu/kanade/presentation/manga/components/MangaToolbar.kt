package eu.kanade.presentation.manga.components

import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.DropdownMenuItem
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

    val overflowItems = buildList<Pair<String, () -> Unit>> {
                    add(stringResource(MR.strings.action_webview_refresh) to onClickRefresh)
                    if (onClickEditCategory != null) {
                        add(stringResource(MR.strings.action_edit_categories) to onClickEditCategory)
                    }
                    if (onClickMigrate != null) {
                        add(stringResource(MR.strings.action_migrate) to onClickMigrate)
                    }
                    if (onClickShare != null) {
                        add(stringResource(MR.strings.action_share) to onClickShare)
                    }
                    add(stringResource(MR.strings.action_notes) to onClickEditNotes)
                    // SY -->
                    if (onClickMerge != null) {
                        add(stringResource(SYMR.strings.merge) to onClickMerge)
                    }
                    if (onClickEditInfo != null) {
                        add(stringResource(SYMR.strings.action_edit_info) to onClickEditInfo)
                    }
                    // KMK -->
                    if (onClickRelatedMangas != null) {
                        add(stringResource(KMR.strings.pref_source_related_mangas) to onClickRelatedMangas)
                    }
                    // KMK <--
                    if (onClickRecommend != null) {
                        add(stringResource(SYMR.strings.az_recommends) to onClickRecommend)
                    }
                    if (onClickMergedSettings != null) {
                        add(stringResource(SYMR.strings.merge_settings) to onClickMergedSettings)
                    }
                    // SY <--
                    // KMK -->
                    if (onOpenMangaFolder != null) {
                        add(stringResource(KMR.strings.action_open_folder) to onOpenMangaFolder)
                    }
                    add(stringResource(KMR.strings.action_clear_manga) to onClearManga)
                    if (onClickSourceSettings != null) {
                        add(stringResource(MR.strings.source_settings) to onClickSourceSettings)
                    }
                    if (isDebugBuildType) {
                        add("Colors Palette" to onPaletteScreenClick)
                    }
                    // KMK <--
    }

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
    val titleStyle = MaterialTheme.typography.titleLarge
    var downloadExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            // Soft gradient instead of a solid bar once the page is scrolled.
            .drawBehind {
                val alpha = backgroundAlphaProvider()
                if (alpha <= 0.001f) return@drawBehind
                val extra = 28.dp.toPx()
                val total = size.height + extra
                val steps = 6
                val brush = Brush.verticalGradient(
                    colorStops = Array(steps + 1) { i ->
                        val t = i / steps.toFloat()
                        val s = t * t * (3f - 2f * t)
                        t to fadeColor.copy(alpha = alpha * (1f - s))
                    },
                    startY = 0f,
                    endY = total,
                )
                drawRect(brush = brush, size = Size(size.width, total))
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
                onClick = navigateUp,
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
        Box(
            modifier = Modifier
                .weight(1f)
                .height(MangaActionButtonSize)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (searchQuery != null) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { onSearchQueryChange(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(KMR.strings.action_search_chapters),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
            } else {
                Text(
                    text = title,
                    style = titleStyle,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(titleAlphaProvider()),
                )
            }
        }

        Spacer(Modifier.width(4.dp))
        val hasDownload = onClickDownload != null
        if (hasDownload) {
            Box {
                MangaActionSegment(shape = MangaSegmentStartShape) {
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
        if (hasDownload) Spacer(Modifier.width(2.dp))
        MangaActionSegment(shape = if (hasDownload) MangaSegmentMiddleShape else MangaSegmentStartShape) {
            MangaActionIconButton(
                icon = if (isSearching) Icons.Outlined.Close else Icons.Outlined.Search,
                contentDescription = stringResource(MR.strings.action_search),
                onClick = { onSearchQueryChange(if (isSearching) null else "") },
            )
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
                    overflowItems.forEach { (itemTitle, itemClick) ->
                        DropdownMenuItem(
                            text = { Text(text = itemTitle) },
                            onClick = {
                                overflowExpanded = false
                                itemClick()
                            },
                        )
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
