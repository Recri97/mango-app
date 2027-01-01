package eu.kanade.presentation.reader.appbars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.reader.components.ChapterNavigator
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.reader.setting.ReaderDockControl
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.ui.reader.viewer.Viewer
import eu.kanade.tachiyomi.ui.reader.viewer.pager.R2LPagerViewer
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

private val readerBarsSlideAnimationSpec = tween<IntOffset>(200)
private val readerBarsFadeAnimationSpec = tween<Float>(150)

// SY -->
enum class NavBarType {
    VerticalRight,
    VerticalLeft,
    Bottom,
}
// SY <--

@Composable
fun ReaderAppBars(
    visible: Boolean,

    mangaTitle: String?,
    chapterTitle: String?,
    navigateUp: () -> Unit,
    onClickTopAppBar: () -> Unit,
    bookmarked: Boolean,
    onToggleBookmarked: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,

    viewer: Viewer?,
    onNextChapter: () -> Unit,
    enabledNext: Boolean,
    onPreviousChapter: () -> Unit,
    enabledPrevious: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,

    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    // SY -->
    isExhToolsVisible: Boolean,
    onSetExhUtilsVisibility: (Boolean) -> Unit,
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
    navBarType: NavBarType,
    currentPageText: String,
    dockControls: String,
    currentReadingMode: ReadingMode,
    dualPageSplitEnabled: Boolean,
    doublePages: Boolean,
    onClickChapterList: () -> Unit,
    onClickPageLayout: () -> Unit,
    onClickShiftPage: () -> Unit,
    // SY <--
) {
    val isRtl = viewer is R2LPagerViewer
    val backgroundColor = MaterialTheme.colorScheme
        .surfaceColorAtElevation(3.dp)
        .copy(alpha = if (isSystemInDarkTheme()) 0.9f else 0.95f)
    // KMK -->
    // Keeps the chapter navigator and ExhUtils clear of side system navigation buttons and display cutouts
    // (e.g. in landscape)
    val navigatorInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
    // KMK <--

    Column(modifier = Modifier.fillMaxHeight()) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { -it }, animationSpec = readerBarsSlideAnimationSpec) +
                fadeIn(animationSpec = readerBarsFadeAnimationSpec),
            exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = readerBarsSlideAnimationSpec) +
                fadeOut(animationSpec = readerBarsFadeAnimationSpec),
        ) {
            // SY -->
            Column {
                // SY <--
                ReaderTopBar(
                    modifier = Modifier.clickable(onClick = onClickTopAppBar),
                    mangaTitle = mangaTitle,
                    chapterTitle = chapterTitle,
                    navigateUp = navigateUp,
                    bookmarked = bookmarked,
                    onToggleBookmarked = onToggleBookmarked,
                    // SY -->
                    onOpenInWebView = null, // onOpenInWebView,
                    onOpenInBrowser = null, // onOpenInBrowser,
                    onShare = null, // onShare,
                    // SY <--
                    isAutoScroll = isAutoScroll,
                    isAutoScrollEnabled = isAutoScrollEnabled,
                    onToggleAutoscroll = onToggleAutoscroll,
                    autoScrollFrequency = autoScrollFrequency,
                    onSetAutoScrollFrequency = onSetAutoScrollFrequency,
                    onClickAutoScrollHelp = onClickAutoScrollHelp,
                    onClickRetryAll = onClickRetryAll,
                    onClickRetryAllHelp = onClickRetryAllHelp,
                    onClickBoostPage = onClickBoostPage,
                    onClickBoostPageHelp = onClickBoostPageHelp,
                )
            }
            // SY <--
        }

        // KMK -->
        when (navBarType) {
            NavBarType.VerticalLeft -> {
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = readerBarsSlideAnimationSpec,
                    ) +
                        fadeIn(animationSpec = readerBarsFadeAnimationSpec),
                    exit = slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = readerBarsSlideAnimationSpec,
                    ) +
                        fadeOut(animationSpec = readerBarsFadeAnimationSpec),
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.Start),
                ) {
                    ChapterNavigator(
                        isRtl = isRtl,
                        onNextChapter = onNextChapter,
                        enabledNext = enabledNext,
                        onPreviousChapter = onPreviousChapter,
                        enabledPrevious = enabledPrevious,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onPageIndexChange = onPageIndexChange,
                        // SY -->
                        isVerticalSlider = true,
                        currentPageText = currentPageText,
                        // SY <--
                        modifier = Modifier.windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.Start)),
                    )
                }
            }

            NavBarType.VerticalRight -> {
                AnimatedVisibility(
                    visible = visible,
                    enter = slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = readerBarsSlideAnimationSpec,
                    ) +
                        fadeIn(animationSpec = readerBarsFadeAnimationSpec),
                    exit = slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = readerBarsSlideAnimationSpec,
                    ) +
                        fadeOut(animationSpec = readerBarsFadeAnimationSpec),
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.End),
                ) {
                    ChapterNavigator(
                        isRtl = isRtl,
                        onNextChapter = onNextChapter,
                        enabledNext = enabledNext,
                        onPreviousChapter = onPreviousChapter,
                        enabledPrevious = enabledPrevious,
                        currentPage = currentPage,
                        totalPages = totalPages,
                        onPageIndexChange = onPageIndexChange,
                        // SY -->
                        isVerticalSlider = true,
                        currentPageText = currentPageText,
                        // SY <--
                        modifier = Modifier.windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.End)),
                    )
                }
            }
            // KMK <--
            else -> Spacer(modifier = Modifier.weight(1f))
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = readerBarsSlideAnimationSpec) +
                fadeIn(animationSpec = readerBarsFadeAnimationSpec),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = readerBarsSlideAnimationSpec) +
                fadeOut(animationSpec = readerBarsFadeAnimationSpec),
        ) {
            // Mango: DropSauce style dock holds the buttons and the horizontal page slider
            ReaderDock(
                items = rememberDockItems(
                    dockControls = dockControls,
                    // The vertical navigator already has the slider and the chapter buttons
                    showNavigation = navBarType == NavBarType.Bottom,
                    isRtl = isRtl,
                    enabledNext = enabledNext,
                    enabledPrevious = enabledPrevious,
                    onNextChapter = onNextChapter,
                    onPreviousChapter = onPreviousChapter,
                    readingMode = readingMode,
                    onClickReadingMode = onClickReadingMode,
                    orientation = orientation,
                    onClickOrientation = onClickOrientation,
                    cropEnabled = cropEnabled,
                    onClickCropBorder = onClickCropBorder,
                    onClickSettings = onClickSettings,
                    currentReadingMode = currentReadingMode,
                    dualPageSplitEnabled = dualPageSplitEnabled,
                    doublePages = doublePages,
                    onClickChapterList = onClickChapterList,
                    onClickWebView = onOpenInWebView,
                    onClickBrowser = onOpenInBrowser,
                    onClickShare = onShare,
                    onClickPageLayout = onClickPageLayout,
                    onClickShiftPage = onClickShiftPage,
                ),
                isRtl = isRtl,
                currentPage = currentPage,
                currentPageText = currentPageText,
                totalPages = totalPages,
                onPageIndexChange = onPageIndexChange,
                modifier = Modifier
                    .windowInsetsPadding(navigatorInsets.only(WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(bottom = 18.dp), // same Y as the floating nav bar
            )
        }
    }
}

@Composable
private fun rememberDockItems(
    dockControls: String,
    showNavigation: Boolean,
    isRtl: Boolean,
    enabledNext: Boolean,
    enabledPrevious: Boolean,
    onNextChapter: () -> Unit,
    onPreviousChapter: () -> Unit,
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    currentReadingMode: ReadingMode,
    dualPageSplitEnabled: Boolean,
    doublePages: Boolean,
    onClickChapterList: () -> Unit,
    onClickWebView: (() -> Unit)?,
    onClickBrowser: (() -> Unit)?,
    onClickShare: (() -> Unit)?,
    onClickPageLayout: () -> Unit,
    onClickShiftPage: () -> Unit,
): List<ReaderDockItem> {
    val items = mutableListOf<ReaderDockItem>()

    val titles = ReaderDockControl.entries.associateWith { stringResource(it.titleRes) }

    fun add(
        control: ReaderDockControl,
        icon: Painter,
        label: String = titles.getValue(control),
        enabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        items += ReaderDockItem(control.value, label, icon, enabled, onClick)
    }

    ReaderDockControl.parse(dockControls).filter { it.enabled }.forEach { entry ->
        val control = entry.control
        key(control) {
            when (control) {
                ReaderDockControl.PreviousChapter -> if (showNavigation) {
                    add(
                        control = control,
                        icon = rememberVectorPainter(MaterialSymbols.Rounded.SkipPrevious),
                        label = stringResource(
                            if (isRtl) MR.strings.action_next_chapter else MR.strings.action_previous_chapter,
                        ),
                        enabled = if (isRtl) enabledNext else enabledPrevious,
                        onClick = if (isRtl) onNextChapter else onPreviousChapter,
                    )
                }

                ReaderDockControl.Slider -> if (showNavigation) {
                    items += ReaderDockItem(control.value, titles.getValue(control), icon = null)
                }

                ReaderDockControl.NextChapter -> if (showNavigation) {
                    add(
                        control = control,
                        icon = rememberVectorPainter(MaterialSymbols.Rounded.SkipNext),
                        label = stringResource(
                            if (isRtl) MR.strings.action_previous_chapter else MR.strings.action_next_chapter,
                        ),
                        enabled = if (isRtl) enabledPrevious else enabledNext,
                        onClick = if (isRtl) onPreviousChapter else onNextChapter,
                    )
                }

                ReaderDockControl.Chapters ->
                    add(control, rememberDockPainter(control), onClick = onClickChapterList)

                ReaderDockControl.WebView -> if (onClickWebView != null) {
                    add(control, rememberDockPainter(control), onClick = onClickWebView)
                }

                ReaderDockControl.Browser -> if (onClickBrowser != null) {
                    add(control, rememberDockPainter(control), onClick = onClickBrowser)
                }

                ReaderDockControl.Share -> if (onClickShare != null) {
                    add(control, rememberDockPainter(control), onClick = onClickShare)
                }

                ReaderDockControl.ReadingMode ->
                    add(control, painterResource(readingMode.iconRes), onClick = onClickReadingMode)

                ReaderDockControl.Rotation ->
                    add(control, rememberVectorPainter(orientation.icon), onClick = onClickOrientation)

                ReaderDockControl.CropBorders -> add(
                    control,
                    painterResource(if (cropEnabled) R.drawable.ic_crop_24dp else R.drawable.ic_crop_off_24dp),
                    onClick = onClickCropBorder,
                )

                ReaderDockControl.PageLayout ->
                    if (!dualPageSplitEnabled && ReadingMode.isPagerType(currentReadingMode.flagValue)) {
                        add(control, rememberDockPainter(control), onClick = onClickPageLayout)
                    }

                ReaderDockControl.Settings -> {
                    // Only there with double pages, right before the settings button
                    if (doublePages) {
                        items += ReaderDockItem(
                            key = "shift",
                            label = stringResource(SYMR.strings.shift_double_pages),
                            icon = painterResource(R.drawable.ic_page_next_outline_24dp),
                            onClick = onClickShiftPage,
                        )
                    }
                    add(control, rememberDockPainter(control), onClick = onClickSettings)
                }
            }
        }
    }
    return items
}

/** The icon of a control when nothing about the current chapter changes it. */
@Composable
fun rememberDockPainter(control: ReaderDockControl): Painter {
    return when (control) {
        ReaderDockControl.PreviousChapter -> rememberVectorPainter(MaterialSymbols.Rounded.SkipPrevious)
        ReaderDockControl.NextChapter -> rememberVectorPainter(MaterialSymbols.Rounded.SkipNext)
        ReaderDockControl.Slider -> rememberVectorPainter(MaterialSymbols.Rounded.DragHandle)
        ReaderDockControl.Chapters -> rememberVectorPainter(MaterialSymbols.Rounded.FormatListNumbered)
        ReaderDockControl.WebView -> rememberVectorPainter(MaterialSymbols.Rounded.Public)
        ReaderDockControl.Browser -> rememberVectorPainter(MaterialSymbols.Rounded.Explore)
        ReaderDockControl.Share -> rememberVectorPainter(MaterialSymbols.Rounded.Share)
        ReaderDockControl.ReadingMode -> painterResource(R.drawable.ic_reader_default_24dp)
        ReaderDockControl.Rotation -> rememberVectorPainter(ReaderOrientation.FREE.icon)
        ReaderDockControl.CropBorders -> painterResource(R.drawable.ic_crop_24dp)
        ReaderDockControl.PageLayout -> painterResource(R.drawable.ic_book_open_variant_24dp)
        ReaderDockControl.Settings -> rememberVectorPainter(MaterialSymbols.Rounded.Settings)
    }
}
