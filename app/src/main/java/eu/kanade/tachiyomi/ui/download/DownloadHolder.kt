package eu.kanade.tachiyomi.ui.download

import android.view.View
import androidx.recyclerview.widget.ItemTouchHelper
import eu.davidea.viewholders.FlexibleViewHolder
import eu.kanade.presentation.theme.colorscheme.AndroidViewColorScheme.Companion.setColors
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.databinding.DownloadItemBinding
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import eu.kanade.presentation.components.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ViewCompositionStrategy
import eu.kanade.presentation.components.MenuItemIcon
import eu.kanade.presentation.components.RevealDropdownMenu
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Class used to hold the data of a download.
 * All the elements from the layout file "download_item" are available in this class.
 *
 * @param view the inflated view for this holder.
 * @constructor creates a new download holder.
 */
class DownloadHolder(private val view: View, val adapter: DownloadAdapter) :
    FlexibleViewHolder(view, adapter) {

    private val binding = DownloadItemBinding.bind(view)

    init {
        setDragHandleView(binding.reorder)
        // Mango -->
        binding.menu.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.menu.setContent {
            MaterialTheme(colorScheme = adapter.composeColorScheme) {
                DownloadItemMenu()
            }
        }
        // Mango <--
    }

    private lateinit var download: Download

    /**
     * Binds this holder with the given download.
     *
     * @param download The download to bind.
     */
    fun bind(download: Download) {
        this.download = download
        // Update the chapter name.
        binding.chapterTitle.text = download.chapter.name

        // Update the manga title
        binding.mangaFullTitle.text = download.manga.title

        // Update the progress bar and the number of downloaded pages
        val pages = download.pages
        if (pages == null) {
            binding.downloadProgress.progress = 0
            binding.downloadProgress.max = 1
            binding.downloadProgressText.text = ""
        } else {
            binding.downloadProgress.max = pages.size * 100
            notifyProgress()
            notifyDownloadedPages()
        }
        // KMK -->
        binding.downloadProgress.setColors(adapter.colorScheme)
        // KMK <--
    }

    /**
     * Updates the progress bar of the download.
     */
    fun notifyProgress() {
        val pages = download.pages ?: return
        if (binding.downloadProgress.max == 1) {
            binding.downloadProgress.max = pages.size * 100
        }
        binding.downloadProgress.setProgressCompat(download.totalProgress, true)
    }

    /**
     * Updates the text field of the number of downloaded pages.
     */
    fun notifyDownloadedPages() {
        val pages = download.pages ?: return
        binding.downloadProgressText.text = "${download.downloadedImages}/${pages.size}"
    }

    override fun onItemReleased(position: Int) {
        super.onItemReleased(position)
        adapter.downloadItemListener.onItemReleased(position)
        binding.container.isDragged = false
    }

    override fun onActionStateChanged(position: Int, actionState: Int) {
        super.onActionStateChanged(position, actionState)
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
            binding.container.isDragged = true
        }
    }

    // Mango -->
    @androidx.compose.runtime.Composable
    private fun DownloadItemMenu() {
        var expanded by remember { mutableStateOf(false) }
        var showTop by remember { mutableStateOf(true) }
        var showBottom by remember { mutableStateOf(true) }
        Box {
            IconButton(
                onClick = {
                    showTop = bindingAdapterPosition > 1
                    showBottom = bindingAdapterPosition != adapter.itemCount - 1
                    expanded = true
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(MR.strings.action_menu),
                )
            }
            RevealDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                @androidx.compose.runtime.Composable
                fun item(title: String, icon: ImageVector, id: Int) {
                    DropdownMenuItem(
                        text = { Text(title) },
                        leadingIcon = { MenuItemIcon(icon) },
                        onClick = {
                            expanded = false
                            adapter.downloadItemListener.onMenuItemClick(bindingAdapterPosition, id)
                        },
                    )
                }
                if (showTop) item(stringResource(MR.strings.action_move_to_top), Icons.Outlined.VerticalAlignTop, R.id.move_to_top)
                item(stringResource(MR.strings.action_move_to_top_all_for_series), Icons.Outlined.KeyboardDoubleArrowUp, R.id.move_to_top_series)
                if (showBottom) item(stringResource(MR.strings.action_move_to_bottom), Icons.Outlined.VerticalAlignBottom, R.id.move_to_bottom)
                item(stringResource(MR.strings.action_move_to_bottom_all_for_series), Icons.Outlined.KeyboardDoubleArrowDown, R.id.move_to_bottom_series)
                item(stringResource(MR.strings.action_cancel), Icons.Outlined.Close, R.id.cancel_download)
                item(stringResource(MR.strings.cancel_all_for_series), Icons.Outlined.ClearAll, R.id.cancel_series)
                item(stringResource(MR.strings.action_show_manga), Icons.Outlined.OpenInNew, R.id.show_manga)
            }
        }
    }
    // Mango <--
}
