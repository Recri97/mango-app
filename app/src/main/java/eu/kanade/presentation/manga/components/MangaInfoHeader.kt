package eu.kanade.presentation.manga.components

import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import exh.source.MERGED_SOURCE_ID
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.ContentCopy
import tachiyomi.presentation.core.components.MorphFilledTonalButton as FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.components.detailCardColor
import eu.kanade.tachiyomi.source.Source
import eu.kanade.presentation.components.floatingBorder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HourglassDisabled
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableFloatState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.mikepenz.markdown.utils.getUnescapedTextInNode
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.RevealDropdownMenu
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.system.copyToClipboard
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.findChildOfType
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.library.service.LibraryPreferences.Companion.MANGA_NON_COMPLETED
import tachiyomi.domain.manga.interactor.FetchInterval
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.clickableNoIndication
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.secondaryItemAlpha
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import tachiyomi.domain.manga.model.MangaCover as DomainMangaCover

@Composable
fun MangaInfoBox(
    isTabletUi: Boolean,
    appBarPadding: Dp,
    manga: Manga,
    sourceName: String,
    isStubSource: Boolean,
    // KMK -->
    isSourceIncognito: Boolean,
    // KMK <--
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    favorite: Boolean,
    categoryNames: List<String>,
    onAddToLibraryClicked: () -> Unit,
    onEditCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
    source: Source? = null,
    // KMK -->
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    onCoverLoaded: (DomainMangaCover) -> Unit,
    coverRatio: MutableFloatState,
    // KMK <--
) {
    // KMK -->
    val usePanoramaCover by Injekt.get<UiPreferences>().usePanoramaCoverMangaInfo.collectAsState()
    // KMK <--
    Box(modifier = modifier) {
        // Backdrop
        val backdropGradientColors = listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.background,
        )
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(manga)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            // KMK -->
            onSuccess = { result ->
                val image = result.result.image
                coverRatio.floatValue = image.height.toFloat() / image.width
            },
            // KMK <--
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = backdropGradientColors,
                            // KMK -->
                            startY = size.height / 2,
                            // KMK <--
                        ),
                    )
                }
                // KMK -->
                .background(MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.4f))
                .blur(7.dp)
                // .blur(4.dp)
                // KMK <--
                .alpha(0.2f),
        )

        // Manga & source info
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            if (!isTabletUi) {
                MangaAndSourceTitlesSmall(
                    appBarPadding = appBarPadding,
                    manga = manga,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    // KMK -->
                    isSourceIncognito = isSourceIncognito,
                    // KMK <--
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                    // KMK -->
                    librarySearch = librarySearch,
                    onSourceClick = onSourceClick,
                    onCoverLoaded = onCoverLoaded,
                    coverRatio = coverRatio,
                    usePanoramaCover = usePanoramaCover,
                    // KMK <--
                    favorite = favorite,
                    categoryNames = categoryNames,
                    onAddToLibraryClicked = onAddToLibraryClicked,
                    onEditCategory = onEditCategory,
                    source = source,
                )
            } else {
                MangaAndSourceTitlesLarge(
                    appBarPadding = appBarPadding,
                    manga = manga,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    // KMK -->
                    isSourceIncognito = isSourceIncognito,
                    // KMK <--
                    onCoverClick = onCoverClick,
                    doSearch = doSearch,
                    // KMK -->
                    librarySearch = librarySearch,
                    onSourceClick = onSourceClick,
                    onCoverLoaded = onCoverLoaded,
                    coverRatio = coverRatio,
                    usePanoramaCover = usePanoramaCover,
                    // KMK <--
                    favorite = favorite,
                    categoryNames = categoryNames,
                    onAddToLibraryClicked = onAddToLibraryClicked,
                    onEditCategory = onEditCategory,
                )
            }
        }
    }
}

@Composable
fun MangaActionRow(
    trackingCount: Int,
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,
    onEditIntervalClicked: (() -> Unit)?,
    // KMK -->
    status: Long,
    interval: Int,
    // KMK <--
    modifier: Modifier = Modifier,
) {
    // KMK -->
    val libraryPreferences: LibraryPreferences = Injekt.get()
    val restrictions = libraryPreferences.autoUpdateMangaRestrictions.get()
    val notSkipCompleted = MANGA_NON_COMPLETED !in restrictions || status != SManga.COMPLETED.toLong()
    val selectedInterval by remember(interval) { mutableIntStateOf(if (interval < 0) -interval else 0) }
    // KMK <--
    val primary = MaterialTheme.colorScheme.primary
    val defaultColor = MaterialTheme.colorScheme.onSurface
    val pillColor = detailCardColor()

    // TODO: show something better when using custom interval
    val nextUpdateDays = remember(nextUpdate, selectedInterval, notSkipCompleted) {
        return@remember if (nextUpdate != null &&
            // KMK -->
            notSkipCompleted
            // KMK <--
        ) {
            val now = Instant.now()
            now.until(nextUpdate, ChronoUnit.DAYS).toInt().coerceAtLeast(0)
                // KMK -->
                .takeIf { selectedInterval != FetchInterval.MANUAL_DISABLE }
                ?: FetchInterval.MANUAL_DISABLE
            // KMK <--
        } else {
            null
        }
    }

    Column(
        modifier = modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Mango: the three pills are one connected group (like the chips of Browse)
        val lastPillIndex = if (onWebViewClicked != null) 2 else 1
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            MangaPill(
                pillIndex = 0,
                lastPillIndex = lastPillIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                text = when (nextUpdateDays) {
                    null -> stringResource(MR.strings.not_applicable)
                    0 -> stringResource(MR.strings.manga_interval_expected_update_soon)
                    // KMK -->
                    FetchInterval.MANUAL_DISABLE -> stringResource(MR.strings.disabled)
                    // KMK <--
                    else -> pluralStringResource(
                        MR.plurals.day,
                        count = nextUpdateDays,
                        nextUpdateDays,
                    )
                },
                icon = Icons.Default.HourglassEmpty
                    // KMK -->
                    .takeIf { nextUpdateDays != FetchInterval.MANUAL_DISABLE }
                    ?: Icons.Default.HourglassDisabled,
                // KMK <--
                containerColor = pillColor,
                contentColor = defaultColor,
                iconTint = if (isUserIntervalMode || nextUpdateDays?.let { it <= 1 } == true) {
                    primary
                } else {
                    defaultColor
                },
                onClick = { onEditIntervalClicked?.invoke() },
            )
            MangaPill(
                pillIndex = 1,
                lastPillIndex = lastPillIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                text = if (trackingCount == 0) {
                    stringResource(MR.strings.manga_tracking_tab)
                } else {
                    pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
                },
                icon = if (trackingCount == 0) Icons.Outlined.Sync else Icons.Outlined.Done,
                containerColor = pillColor,
                contentColor = defaultColor,
                iconTint = if (trackingCount == 0) defaultColor else primary,
                onClick = onTrackingClicked,
            )
            if (onWebViewClicked != null) {
                MangaPill(
                    pillIndex = 2,
                    lastPillIndex = lastPillIndex,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp),
                    text = stringResource(MR.strings.action_web_view),
                    icon = Icons.Outlined.Public,
                    containerColor = pillColor,
                    contentColor = defaultColor,
                    iconTint = primary,
                    onClick = onWebViewClicked,
                    onLongClick = onWebViewLongClicked,
                )
            }
        }
    }
}

@Composable
private fun MangaPill(
    pillIndex: Int,
    lastPillIndex: Int,
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = contentColor,
    onLongClick: (() -> Unit)? = null,
) {
    val pressSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() } // Mango: less rounded while held
    val pillPressed by pressSource.collectIsPressedAsState()
    val pillPress = tachiyomi.presentation.core.components.rememberPressProgress(pillPressed)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val pillShape = remember(pillIndex, lastPillIndex, pillPress, density) {
        ConnectedPillShape(
            isFirst = pillIndex == 0,
            isLast = pillIndex == lastPillIndex,
            press = pillPress,
            innerPx = with(density) { 10.dp.toPx() },
            pressedPx = with(density) { 4.dp.toPx() },
        )
    }
    Surface(
        modifier = modifier,
        shape = pillShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    interactionSource = pressSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ExpandableMangaDescription(
    defaultExpandState: Boolean,
    description: String?,
    tagsProvider: () -> List<String>?,
    notes: String,
    onTagSearch: (String) -> Unit,
    onCopyTagToClipboard: (tag: String) -> Unit,
    onEditNotes: () -> Unit,
    // SY -->
    searchMetadataChips: SearchMetadataChips?,
    doSearch: (query: String, global: Boolean) -> Unit,
    // SY <--
    modifier: Modifier = Modifier,
) {
    // KMK -->
    val uiPreferences = Injekt.get<UiPreferences>()
    val pureDarkMode = uiPreferences.themeDarkAmoled.get()
    // KMK <--
    Column(modifier = modifier) {
        val (expanded, onExpanded) = rememberSaveable {
            mutableStateOf(defaultExpandState)
        }
        val desc =
            description.takeIf { !it.isNullOrBlank() } ?: stringResource(MR.strings.description_placeholder)

        // Description and genres live together in one rounded card.
        val cardColor = detailCardColor()
        var showMenu by remember { mutableStateOf(false) }
        var tagSelected by remember { mutableStateOf("") }
        // Mango --> remember where the finger touched a genre chip, so the menu opens there
        var tagsOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var tagsTouch by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val menuDensity = androidx.compose.ui.platform.LocalDensity.current
        val tagMenuAnchor = with(menuDensity) {
            val x = (tagsOrigin.x + tagsTouch.x).toInt()
            val y = (tagsOrigin.y + tagsTouch.y).toInt()
            androidx.compose.ui.unit.IntRect(
                left = x,
                top = y - 22.dp.roundToPx(),
                right = x + 120.dp.roundToPx(),
                bottom = y + 22.dp.roundToPx(),
            )
        }
        // Mango <--
        RevealDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            anchorRect = tagMenuAnchor, // Mango
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(MR.strings.action_search)) },
                leadingIcon = { eu.kanade.presentation.components.MenuItemIcon(androidx.compose.material.icons.Icons.Outlined.Search) }, // Mango
                onClick = {
                    onTagSearch(tagSelected)
                    showMenu = false
                },
            )
            // SY -->
            DropdownMenuItem(
                text = { Text(text = stringResource(MR.strings.action_global_search)) },
                leadingIcon = { eu.kanade.presentation.components.MenuItemIcon(androidx.compose.material.icons.Icons.Outlined.TravelExplore) }, // Mango
                onClick = {
                    doSearch(tagSelected, true)
                    showMenu = false
                },
            )
            // SY <--
            DropdownMenuItem(
                text = { Text(text = stringResource(MR.strings.action_copy_to_clipboard)) },
                leadingIcon = { eu.kanade.presentation.components.MenuItemIcon(androidx.compose.material.icons.Icons.Outlined.ContentCopy) }, // Mango
                onClick = {
                    onCopyTagToClipboard(tagSelected)
                    showMenu = false
                },
            )
        }
        val cardShape = RoundedCornerShape(24.dp)
        Surface(
            modifier = Modifier
                .padding(top = 16.dp, bottom = 12.dp)
                .padding(horizontal = 16.dp)
                .fillMaxWidth(),
            shape = cardShape,
            color = cardColor,
        ) {
            Column(
                modifier = Modifier
                    .clickableNoIndication { onExpanded(!expanded) }
                    .padding(vertical = 16.dp),
            ) {
                Text(
                    text = stringResource(KMR.strings.manga_description_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                MangaSummary(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    description = desc,
                    expanded = expanded,
                    notes = notes,
                    onEditNotesClicked = onEditNotes,
                    containerColor = cardColor,
                )
                val tags = tagsProvider()
                if (!tags.isNullOrEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                            .fillMaxWidth()
                            // Mango -->
                            .onGloballyPositioned { tagsOrigin = it.positionInWindow() }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial,
                                    )
                                    tagsTouch = down.position
                                }
                            },
                        // Mango <--
                    ) {
                        if (expanded) {
                            // SY -->
                            if (searchMetadataChips != null) {
                                NamespaceTags(
                                    tags = searchMetadataChips,
                                    activeTag = if (showMenu) tagSelected else null, // Mango
                                    onClick = {
                                        tagSelected = it
                                        showMenu = true
                                    },
                                    // KMK -->
                                    pureDarkMode = pureDarkMode,
                                    // KMK <--
                                )
                            } else {
                                // SY <--
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                                ) {
                                    tags.forEach {
                                        TagsChip(
                                            modifier = DefaultTagChipModifier,
                                            text = it,
                                            active = showMenu && tagSelected == it, // Mango
                                            onClick = {
                                                tagSelected = it
                                                showMenu = true
                                            },
                                            // KMK -->
                                            pureDarkMode = pureDarkMode,
                                            // KMK <--
                                        )
                                    }
                                }
                            }
                        } else {
                            // Swipe left / right while collapsed
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                            ) {
                                items(items = tags) {
                                    TagsChip(
                                        modifier = DefaultTagChipModifier,
                                        text = it,
                                        active = showMenu && tagSelected == it, // Mango
                                        onClick = {
                                            tagSelected = it
                                            showMenu = true
                                        },
                                        // KMK -->
                                        pureDarkMode = pureDarkMode,
                                        // KMK <--
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaAndSourceTitlesLarge(
    appBarPadding: Dp,
    manga: Manga,
    sourceName: String,
    isStubSource: Boolean,
    // KMK -->
    isSourceIncognito: Boolean,
    // KMK <--
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    // KMK -->
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    onCoverLoaded: (DomainMangaCover) -> Unit,
    coverRatio: MutableFloatState,
    usePanoramaCover: Boolean = false,
    // KMK <--
    favorite: Boolean,
    categoryNames: List<String>,
    onAddToLibraryClicked: () -> Unit,
    onEditCategory: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // KMK -->
        if (usePanoramaCover && coverRatio.floatValue <= RatioSwitchToPanorama) {
            MangaCover.Panorama(
                modifier = Modifier.fillMaxWidth(0.65f),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                // Same corner radius as the covers in the library
                shape = RoundedCornerShape(14.dp),
                onClick = onCoverClick,
                // KMK -->
                onCoverLoaded = { mangaCover, result ->
                    val image = result.result.image
                    coverRatio.floatValue = image.height.toFloat() / image.width
                    onCoverLoaded(mangaCover)
                },
                // KMK <--
            )
        } else {
            // KMK <--
            MangaCover.Book(
                modifier = Modifier.fillMaxWidth(0.65f),
                data = ImageRequest.Builder(LocalContext.current)
                    .data(manga)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(MR.strings.manga_cover),
                // Same corner radius as the covers in the library
                shape = RoundedCornerShape(14.dp),
                onClick = onCoverClick,
                // KMK -->
                onCoverLoaded = { mangaCover, result ->
                    val image = result.result.image
                    coverRatio.floatValue = image.height.toFloat() / image.width
                    onCoverLoaded(mangaCover)
                },
                // KMK <--
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        MangaContentInfo(
            title = manga.title,
            author = manga.author,
            artist = manga.artist,
            status = manga.status,
            sourceName = sourceName,
            isStubSource = isStubSource,
            // KMK -->
            isSourceIncognito = isSourceIncognito,
            // KMK <--
            doSearch = doSearch,
            textAlign = TextAlign.Center,
            // KMK -->
            librarySearch = librarySearch,
            onSourceClick = onSourceClick,
            // KMK <--
        )
        Spacer(modifier = Modifier.height(16.dp))
        LibraryButton(
            favorite = favorite,
            categoryNames = categoryNames,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MangaAndSourceTitlesSmall(
    appBarPadding: Dp,
    manga: Manga,
    sourceName: String,
    isStubSource: Boolean,
    // KMK -->
    isSourceIncognito: Boolean,
    // KMK <--
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    // KMK -->
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    onCoverLoaded: (DomainMangaCover) -> Unit,
    coverRatio: MutableFloatState,
    usePanoramaCover: Boolean = false,
    // KMK <--
    favorite: Boolean,
    categoryNames: List<String>,
    onAddToLibraryClicked: () -> Unit,
    onEditCategory: (() -> Unit)?,
    source: Source? = null,
) {
    val isPanorama = usePanoramaCover && coverRatio.floatValue <= RatioSwitchToPanorama
    CoverBesideInfo(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = appBarPadding + 16.dp, end = 20.dp),
        spacing = 16.dp,
        panoramaRatio = if (isPanorama) coverRatio.floatValue.coerceAtLeast(0.3f) else null,
    ) {
        val cover = ImageRequest.Builder(LocalContext.current)
            .data(manga)
            .crossfade(true)
            .build()
        val onLoaded: (DomainMangaCover, coil3.compose.AsyncImagePainter.State.Success) -> Unit =
            { mangaCover, result ->
                val image = result.result.image
                coverRatio.floatValue = image.height.toFloat() / image.width
                onCoverLoaded(mangaCover)
            }
        if (isPanorama) {
            MangaCover.Panorama(
                modifier = Modifier,
                data = cover,
                contentDescription = stringResource(MR.strings.manga_cover),
                shape = RoundedCornerShape(20.dp),
                onClick = onCoverClick,
                onCoverLoaded = onLoaded,
                stretch = true,
            )
        } else {
            MangaCover.Book(
                modifier = Modifier,
                data = cover,
                contentDescription = stringResource(MR.strings.manga_cover),
                shape = RoundedCornerShape(20.dp),
                onClick = onCoverClick,
                onCoverLoaded = onLoaded,
                stretch = true,
            )
        }
        // Title + author + status/source (child 1) and the library button (child 2); the layout puts the
        // button at the cover's bottom edge, or right under the texts when they are taller than the cover
        Column {
            MangaCompactTexts(
                title = manga.title,
                author = manga.author,
                artist = manga.artist,
                status = manga.status,
                sourceName = sourceName,
                isStubSource = isStubSource,
                isSourceIncognito = isSourceIncognito,
                doSearch = doSearch,
                librarySearch = librarySearch,
                onSourceClick = onSourceClick,
                source = source,
            )
        }
        LibraryButton(
            favorite = favorite,
            categoryNames = categoryNames,
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Same behaviour as ShotenSauce: the cover has a fixed size, the texts sit to its right starting level with
 * the cover's top edge, and when the texts are taller than the cover the cover stretches to match them.
 */
@Composable
private fun CoverBesideInfo(
    spacing: Dp,
    panoramaRatio: Float?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val space = spacing.roundToPx()
        val coverWidth: Int
        val minCoverHeight: Int
        if (panoramaRatio != null) {
            coverWidth = ((constraints.maxWidth - space) * 0.52f).toInt()
            minCoverHeight = (coverWidth * panoramaRatio).toInt()
        } else {
            coverWidth = 120.dp.roundToPx()
            minCoverHeight = 178.dp.roundToPx()
        }
        val infoWidth = (constraints.maxWidth - coverWidth - space).coerceAtLeast(0)
        val gap = 14.dp.roundToPx()
        val texts = measurables[1].measure(Constraints(maxWidth = infoWidth))
        val button = measurables[2].measure(Constraints(minWidth = infoWidth, maxWidth = infoWidth))
        val coverHeight = maxOf(minCoverHeight, texts.height + gap + button.height)
        val cover = measurables[0].measure(Constraints.fixed(coverWidth, coverHeight))
        layout(constraints.maxWidth, coverHeight) {
            cover.placeRelative(0, 0)
            texts.placeRelative(coverWidth + space, 0)
            button.placeRelative(coverWidth + space, coverHeight - button.height)
        }
    }
}

@Composable
private fun LibraryButton(
    favorite: Boolean,
    categoryNames: List<String>,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val pressSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() } // Mango: less rounded while held
    val shape = tachiyomi.presentation.core.components.rememberPressMorphShape(pressSource, restCorner = 20.dp)
    val container = if (favorite) MaterialTheme.colorScheme.primaryContainer else detailCardColor()
    val content = if (favorite) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier.height(44.dp),
        shape = shape,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    interactionSource = pressSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (favorite) {
                    categoryNames.takeIf { it.isNotEmpty() }?.joinToString(", ")
                        ?: stringResource(MR.strings.in_library)
                } else {
                    stringResource(MR.strings.add_to_library)
                },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MangaCompactTexts(
    title: String,
    author: String?,
    artist: String?,
    status: Long,
    sourceName: String,
    isStubSource: Boolean,
    isSourceIncognito: Boolean,
    doSearch: (query: String, global: Boolean) -> Unit,
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    source: Source? = null,
) {
    val context = LocalContext.current
    var menuText by remember { mutableStateOf<String?>(null) }
    // Short (one line) titles leave spare room, so author and artist are stacked instead of side by side
    var titleLines by remember(title) { mutableStateOf(1) }
    menuText?.let { text ->
        TextActionsDialog(
            text = text,
            onDismiss = { menuText = null },
            onLibrarySearch = {
                librarySearch(text)
                menuText = null
            },
            onGlobalSearch = {
                doSearch(text, true)
                menuText = null
            },
            onCopy = {
                context.copyToClipboard(text, text)
                menuText = null
            },
        )
    }
    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { titleLines = it.lineCount },
        modifier = Modifier.clickableNoIndication(
            onLongClick = { if (title.isNotBlank()) menuText = title },
            onClick = { if (title.isNotBlank()) doSearch(title, true) },
        ),
    )
    // One target per name, so author and artist can each be searched on their own
    val authorName = author?.takeIf { it.isNotBlank() }
    val artistName = artist?.takeIf { it.isNotBlank() && it != authorName }
    Spacer(Modifier.height(8.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (authorName == null && artistName == null) {
            Text(
                text = stringResource(MR.strings.unknown_author),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        listOfNotNull(
            authorName?.let { Icons.Filled.PersonOutline to it },
            artistName?.let { Icons.Filled.Brush to it },
        ).forEach { (icon, name) ->
            Row(
                modifier = Modifier
                    .then(if (titleLines <= 1) Modifier.fillMaxWidth() else Modifier)
                    .clickableNoIndication(
                    onLongClick = { menuText = name },
                    onClick = { doSearch(name, true) },
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InfoPill(
            text = when (status) {
                SManga.ONGOING.toLong() -> stringResource(MR.strings.ongoing)
                SManga.COMPLETED.toLong() -> stringResource(MR.strings.completed)
                SManga.LICENSED.toLong() -> stringResource(MR.strings.licensed)
                SManga.PUBLISHING_FINISHED.toLong() -> stringResource(MR.strings.publishing_finished)
                SManga.CANCELLED.toLong() -> stringResource(MR.strings.cancelled)
                SManga.ON_HIATUS.toLong() -> stringResource(MR.strings.on_hiatus)
                else -> stringResource(MR.strings.unknown)
            },
        )
        // Source name with its language, e.g. "MangaDex (EN)"
        // (always the language code, never a flag emoji)
        val langSuffix = source?.lang
            ?.takeIf { it.isNotBlank() && it != "all" && it != "other" }
            ?.uppercase()
        InfoPill(
            text = when {
                // Merged sources keep their combined name
                source == null || source.id == MERGED_SOURCE_ID -> sourceName
                langSuffix != null -> "${source.name} ($langSuffix)"
                else -> source.name
            },
            onClick = onSourceClick,
            onLongClick = { menuText = sourceName },
            leading = {
                if (source != null) {
                    val domainSource = remember(source) {
                        tachiyomi.domain.source.model.Source(
                            id = source.id,
                            lang = source.lang,
                            name = source.name,
                            supportsLatest = false,
                            isStub = isStubSource,
                        )
                    }
                    SourceIcon(source = domainSource, modifier = Modifier.size(18.dp))
                } else if (isStubSource) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                } else if (isSourceIncognito) {
                    Icon(
                        painter = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_glasses_with_hat_24dp)),
                        contentDescription = stringResource(MR.strings.pref_incognito_mode),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
    }
}

@Composable
private fun InfoPill(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = detailCardColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (onClick != null) {
                        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Suppress("UnusedReceiverParameter")
@Composable
private fun ColumnScope.MangaContentInfo(
    title: String,
    author: String?,
    artist: String?,
    status: Long,
    sourceName: String,
    isStubSource: Boolean,
    // KMK -->
    isSourceIncognito: Boolean,
    // KMK <--
    doSearch: (query: String, global: Boolean) -> Unit,
    textAlign: TextAlign? = LocalTextStyle.current.textAlign,
    // KMK -->
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    titleMaxLines: Int = Int.MAX_VALUE,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    // KMK <--
) {
    val context = LocalContext.current
    // KMK -->
    var showMenu by remember { mutableStateOf(false) }
    var tagSelected by remember { mutableStateOf("") }
    if (showMenu) {
        TextActionsDialog(
            text = tagSelected,
            onDismiss = { showMenu = false },
            onLibrarySearch = {
                librarySearch(tagSelected)
                showMenu = false
            },
            onGlobalSearch = {
                doSearch(tagSelected, true)
                showMenu = false
            },
            onCopy = {
                context.copyToClipboard(tagSelected, tagSelected)
                showMenu = false
            },
        )
    }
    // KMK <--
    Text(
        text = title.ifBlank { stringResource(MR.strings.unknown_title) },
        style = titleStyle,
        maxLines = titleMaxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clickableNoIndication(
            onLongClick = {
                if (title.isNotBlank()) {
                    // KMK -->
                    tagSelected = title
                    showMenu = true
                    // KMK <--
                }
            },
            onClick = { if (title.isNotBlank()) doSearch(title, true) },
        ),
        textAlign = textAlign,
    )

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.PersonOutline,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = author?.takeIf { it.isNotBlank() }
                ?: stringResource(MR.strings.unknown_author),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .clickableNoIndication(
                    onLongClick = {
                        if (!author.isNullOrBlank()) {
                            // KMK -->
                            tagSelected = author
                            showMenu = true
                            // KMK <--
                        }
                    },
                    onClick = { if (!author.isNullOrBlank()) doSearch(author, true) },
                ),
            textAlign = textAlign,
        )
    }

    if (!artist.isNullOrBlank() && author != artist) {
        Row(
            modifier = Modifier.secondaryItemAlpha(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Brush,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .clickableNoIndication(
                        onLongClick = {
                            // KMK -->
                            tagSelected = artist
                            showMenu = true
                            // KMK <--
                        },
                        onClick = { doSearch(artist, true) },
                    ),
                textAlign = textAlign,
            )
        }
    }

    Spacer(modifier = Modifier.height(2.dp))

    Row(
        modifier = Modifier.secondaryItemAlpha(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = when (status) {
                SManga.ONGOING.toLong() -> Icons.Outlined.Schedule
                SManga.COMPLETED.toLong() -> Icons.Outlined.DoneAll
                SManga.LICENSED.toLong() -> Icons.Outlined.AttachMoney
                SManga.PUBLISHING_FINISHED.toLong() -> Icons.Outlined.Done
                SManga.CANCELLED.toLong() -> Icons.Outlined.Close
                SManga.ON_HIATUS.toLong() -> Icons.Outlined.Pause
                else -> Icons.Outlined.Block
            },
            contentDescription = null,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(16.dp),
        )
        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
            Text(
                text = when (status) {
                    SManga.ONGOING.toLong() -> stringResource(MR.strings.ongoing)
                    SManga.COMPLETED.toLong() -> stringResource(MR.strings.completed)
                    SManga.LICENSED.toLong() -> stringResource(MR.strings.licensed)
                    SManga.PUBLISHING_FINISHED.toLong() -> stringResource(MR.strings.publishing_finished)
                    SManga.CANCELLED.toLong() -> stringResource(MR.strings.cancelled)
                    SManga.ON_HIATUS.toLong() -> stringResource(MR.strings.on_hiatus)
                    else -> stringResource(MR.strings.unknown)
                },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            // KMK -->
            if (isSourceIncognito) {
                DotSeparatorText()
                Icon(
                    painter = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_glasses_with_hat_24dp)),
                    contentDescription = stringResource(MR.strings.pref_incognito_mode),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            // KMK <--
            DotSeparatorText()
            if (isStubSource) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = sourceName,
                modifier = Modifier.clickableNoIndication(
                    // KMK -->
                    onLongClick = {
                        tagSelected = sourceName
                        showMenu = true
                    },
                    onClick = {
                        onSourceClick()
                    },
                    // KMK <--
                ),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun descriptionAnnotator(loadImages: Boolean, linkStyle: SpanStyle) = remember(loadImages, linkStyle) {
    markdownAnnotator(
        annotate = { content, child ->
            if (!loadImages && child.type == MarkdownElementTypes.IMAGE) {
                val inlineLink = child.findChildOfType(MarkdownElementTypes.INLINE_LINK)

                val url = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_DESTINATION)
                    ?.getUnescapedTextInNode(content)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.AUTOLINK)
                        ?.findChildOfType(MarkdownTokenTypes.AUTOLINK)
                        ?.getUnescapedTextInNode(content)
                    ?: return@markdownAnnotator false

                val textNode = inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TITLE)
                    ?: inlineLink?.findChildOfType(MarkdownElementTypes.LINK_TEXT)
                val altText = textNode?.findChildOfType(MarkdownTokenTypes.TEXT)
                    ?.getUnescapedTextInNode(content).orEmpty()

                withLink(LinkAnnotation.Url(url = url)) {
                    pushStyle(linkStyle)
                    appendInlineContent(MARKDOWN_INLINE_IMAGE_TAG)
                    append(altText)
                    pop()
                }

                return@markdownAnnotator true
            }

            if (child.type in DISALLOWED_MARKDOWN_TYPES) {
                append(content.substring(child.startOffset, child.endOffset))
                return@markdownAnnotator true
            }

            false
        },
        config = markdownAnnotatorConfig(
            eolAsNewLine = true,
        ),
    )
}

@Composable
private fun MangaSummary(
    description: String,
    notes: String,
    expanded: Boolean,
    onEditNotesClicked: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.background,
) {
    val preferences = remember { Injekt.get<UiPreferences>() }
    val loadImages = remember { preferences.imagesInDescription.get() }
    val animProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        // Same soft spring DropSauce's animateContentSize uses.
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "summary",
    )
    var infoHeight by remember { mutableIntStateOf(0) }
    Layout(
        modifier = modifier.clipToBounds(),
        contents = listOf(
            {
                // shrunk: calculate minimum size when shrunk
                Text(
                    // Shows at least 3 lines if no notes
                    // when there are notes show 6
                    text = if (notes.isBlank()) "\n\n" else "\n\n\n\n\n",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            {
                // actual: the actual displayed content
                Column(
                    modifier = Modifier.onSizeChanged { size ->
                        infoHeight = size.height
                    },
                ) {
                    MangaNotesSection(
                        content = notes,
                        expanded = expanded,
                        onEditNotes = onEditNotesClicked,
                    )
                    SelectionContainer {
                        MarkdownRender(
                            content = description,
                            modifier = Modifier.secondaryItemAlpha(),
                            annotator = descriptionAnnotator(
                                loadImages = loadImages,
                                linkStyle = getMarkdownLinkStyle().toSpanStyle(),
                            ),
                            loadImages = loadImages,
                        )
                    }
                }
            },
            {
                // scrim
                val colors = listOf(Color.Transparent, containerColor)
                // Fade only; tapping the card still expands/collapses it.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(Brush.verticalGradient(colors = colors)),
                )
            },
        ),
    ) { (shrunk, actual, scrim), constraints ->
        val shrunkHeight = shrunk.single()
            .measure(constraints)
            .height
        val heightDelta = infoHeight - shrunkHeight
        val scrimHeight = 24.dp.roundToPx()

        val actualPlaceable = actual.single()
            .measure(constraints)
        val scrimPlaceable = scrim.single()
            .measure(Constraints.fixed(width = constraints.maxWidth, height = scrimHeight))

        val currentHeight = shrunkHeight + ((heightDelta + scrimHeight) * animProgress).roundToInt()
        layout(constraints.maxWidth, currentHeight) {
            actualPlaceable.place(0, 0)

            val scrimY = currentHeight - scrimHeight
            scrimPlaceable.placeWithLayer(0, scrimY) {
                alpha = (1f - animProgress).coerceIn(0f, 1f)
            }
        }
    }
}

private val DefaultTagChipModifier = Modifier.padding(vertical = 4.dp)

/** Long-press menu: the text in a card with a copy button and the two search buttons. */
@Composable
private fun TextActionsDialog(
    text: String,
    onDismiss: () -> Unit,
    onLibrarySearch: () -> Unit,
    onGlobalSearch: () -> Unit,
    onCopy: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Never taller than the space between the toolbar buttons and the Read button
        val maxHeight = (LocalConfiguration.current.screenHeightDp - 85 - 92 - 16).dp
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .heightIn(max = maxHeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            // Mango: same border as the other popup menus
            border = eu.kanade.presentation.components.popupBorder(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Full text, scrolls when it doesn't fit
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    )
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(MR.strings.action_copy_to_clipboard),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onLibrarySearch,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(KMR.strings.action_library_search),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FilledTonalButton(
                        onClick = onGlobalSearch,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(MR.strings.action_global_search),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// Mango -->
/** Shape of a pill of a connected group: pill on the outer side, 10dp towards the neighbour, 4dp while pressed. */
private class ConnectedPillShape(
    private val isFirst: Boolean,
    private val isLast: Boolean,
    private val press: Float,
    private val innerPx: Float,
    private val pressedPx: Float,
) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Outline {
        val full = size.height / 2f
        val rest = innerPx.coerceAtMost(full)
        val less = pressedPx.coerceAtMost(rest)
        // Left / right side: the outer side of the first / last pill stays a pill
        val startRest = if (isFirst) full else rest
        val endRest = if (isLast) full else rest
        val startPressed = if (isFirst && !isLast) startRest else less
        val endPressed = if (isLast && !isFirst) endRest else less
        val start = startRest + (startPressed - startRest) * press
        val end = endRest + (endPressed - endRest) * press
        return androidx.compose.ui.graphics.Outline.Rounded(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(start),
                topRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(end),
                bottomRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(end),
                bottomLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(start),
            ),
        )
    }
}
// Mango <--
