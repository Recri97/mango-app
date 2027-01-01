package mango.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import mihon.app.di.appGraph
import mihon.icons.custommaterialsymbols.CustomMaterialSymbols
import mihon.icons.custommaterialsymbols.rounded.CropOff
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Crop
import mihon.icons.materialsymbols.rounded.DragHandle
import mihon.icons.materialsymbols.rounded.Explore
import mihon.icons.materialsymbols.rounded.FormatListNumbered
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.materialsymbols.rounded.Settings
import mihon.icons.materialsymbols.rounded.Share
import mihon.icons.materialsymbols.rounded.SkipNext
import mihon.icons.materialsymbols.rounded.SkipPrevious
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The reader dock filled with the buttons chosen in the settings. */
@Composable
fun MangoReaderDock(
    isRtl: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageIndexChange: (Int) -> Unit,
    onPageIndexChangeFinished: () -> Unit,
    enabledNext: Boolean,
    onNextChapter: () -> Unit,
    enabledPrevious: Boolean,
    onPreviousChapter: () -> Unit,
    onOpenInWebView: (() -> Unit)?,
    onOpenInBrowser: (() -> Unit)?,
    onShare: (() -> Unit)?,
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    onClickChapterList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preference = remember { context.appGraph.readerPreferences.mangoDockControls }
    val dockControls by preference.collectAsState()

    // Resolved up front: the list below is not built inside composable calls
    val titles = ReaderDockControl.entries.associateWith { stringResource(it.titleRes) }
    val previousTitle = titles.getValue(ReaderDockControl.PreviousChapter)
    val nextTitle = titles.getValue(ReaderDockControl.NextChapter)

    val items = ReaderDockControl.parse(dockControls)
        .filter { it.enabled }
        .mapNotNull { (control, _) ->
            fun item(
                icon: ImageVector? = control.icon,
                label: String = titles.getValue(control),
                enabled: Boolean = true,
                onClick: () -> Unit = {},
            ) = ReaderDockItem(control.value, label, icon, enabled, onClick)

            when (control) {
                // The chapter buttons swap places in right to left reading
                ReaderDockControl.PreviousChapter -> item(
                    label = if (isRtl) nextTitle else previousTitle,
                    enabled = if (isRtl) enabledNext else enabledPrevious,
                    onClick = if (isRtl) onNextChapter else onPreviousChapter,
                )
                ReaderDockControl.Slider -> item(icon = null)
                ReaderDockControl.NextChapter -> item(
                    label = if (isRtl) previousTitle else nextTitle,
                    enabled = if (isRtl) enabledPrevious else enabledNext,
                    onClick = if (isRtl) onPreviousChapter else onNextChapter,
                )
                ReaderDockControl.Chapters -> item(onClick = onClickChapterList)
                ReaderDockControl.WebView -> onOpenInWebView?.let { item(onClick = it) }
                ReaderDockControl.Browser -> onOpenInBrowser?.let { item(onClick = it) }
                ReaderDockControl.Share -> onShare?.let { item(onClick = it) }
                ReaderDockControl.ReadingMode -> item(icon = readingMode.icon, onClick = onClickReadingMode)
                ReaderDockControl.Rotation -> item(icon = orientation.icon, onClick = onClickOrientation)
                ReaderDockControl.CropBorders -> item(
                    icon = if (cropEnabled) {
                        MaterialSymbols.Rounded.Crop
                    } else {
                        CustomMaterialSymbols.Rounded.CropOff
                    },
                    onClick = onClickCropBorder,
                )
                ReaderDockControl.Settings -> item(onClick = onClickSettings)
            }
        }

    ReaderDock(
        items = items,
        isRtl = isRtl,
        currentPage = currentPage,
        currentPageText = currentPage.toString(),
        totalPages = totalPages,
        onPageIndexChange = onPageIndexChange,
        onPageIndexChangeFinished = onPageIndexChangeFinished,
        modifier = modifier,
    )
}

/** The icon of a control when nothing about the current chapter changes it. */
val ReaderDockControl.icon: ImageVector
    get() = when (this) {
        ReaderDockControl.PreviousChapter -> MaterialSymbols.Rounded.SkipPrevious
        ReaderDockControl.Slider -> MaterialSymbols.Rounded.DragHandle
        ReaderDockControl.NextChapter -> MaterialSymbols.Rounded.SkipNext
        ReaderDockControl.Chapters -> MaterialSymbols.Rounded.FormatListNumbered
        ReaderDockControl.WebView -> MaterialSymbols.Rounded.Public
        ReaderDockControl.Browser -> MaterialSymbols.Rounded.Explore
        ReaderDockControl.Share -> MaterialSymbols.Rounded.Share
        ReaderDockControl.ReadingMode -> ReadingMode.DEFAULT.icon
        ReaderDockControl.Rotation -> ReaderOrientation.FREE.icon
        ReaderDockControl.CropBorders -> MaterialSymbols.Rounded.Crop
        ReaderDockControl.Settings -> MaterialSymbols.Rounded.Settings
    }
