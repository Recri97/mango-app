package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.reader.appbars.ReaderDock
import eu.kanade.presentation.reader.appbars.ReaderDockItem
import eu.kanade.presentation.reader.appbars.rememberDockPainter
import eu.kanade.presentation.util.Screen
import eu.kanade.tachiyomi.ui.reader.setting.ReaderDockControl
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import mihon.icons.materialsymbols.MaterialSymbols
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** Mango: preview, visibility and order of the reader dock, like DropSauce. */
class ReaderDockScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val readerPreferences = remember { Injekt.get<ReaderPreferences>() }
        val preference = readerPreferences.readerDockControls
        val saved by preference.collectAsState()
        // Edited in place while dragging, and rebuilt when the preference changes elsewhere (reset)
        val entries = remember { ReaderDockControl.parse(preference.get()).toMutableStateList() }
        var showReset by remember { mutableStateOf(false) }
        var previewPage by remember { mutableIntStateOf(4) }

        fun save() = preference.set(ReaderDockControl.serialize(entries.toList()))

        LaunchedEffect(saved) {
            val parsed = ReaderDockControl.parse(saved)
            if (parsed != entries.toList()) {
                entries.clear()
                entries.addAll(parsed)
            }
        }

        val lazyListState = rememberLazyListState()

        Scaffold(
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(KMR.strings.reader_dock),
                    navigateUp = navigator::pop,
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { paddingValues ->
            val reorderableState = rememberReorderableLazyListState(lazyListState, paddingValues) { from, to ->
                // The preview and header are list items too, so rows are found by key
                val fromIndex = entries.indexOfFirst { it.control.value == from.key }
                val toIndex = entries.indexOfFirst { it.control.value == to.key }
                if (fromIndex != -1 && toIndex != -1) {
                    entries.add(toIndex, entries.removeAt(fromIndex))
                    save()
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = lazyListState,
                contentPadding = paddingValues + PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item(key = "preview") {
                    val items = entries.filter { it.enabled }.map { (control, _) ->
                        ReaderDockItem(
                            key = control.value,
                            label = stringResource(control.titleRes),
                            icon = if (control == ReaderDockControl.Slider) null else rememberDockPainter(control),
                        )
                    }
                    ReaderDock(
                        items = items,
                        isRtl = false,
                        currentPage = previewPage,
                        currentPageText = previewPage.toString(),
                        totalPages = 12,
                        onPageIndexChange = { previewPage = it + 1 },
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }

                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(KMR.strings.reader_dock_customize),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { showReset = true }) {
                            Text(text = stringResource(MR.strings.action_reset))
                        }
                    }
                }

                itemsIndexed(
                    items = entries,
                    key = { _, entry -> entry.control.value },
                ) { index, entry ->
                    ReorderableItem(reorderableState, entry.control.value) {
                        val first = if (index == 0) 24.dp else 4.dp
                        val last = if (index == entries.lastIndex) 24.dp else 4.dp
                        Surface(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(
                                topStart = first,
                                topEnd = first,
                                bottomStart = last,
                                bottomEnd = last,
                            ),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = rememberDockPainter(entry.control),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(entry.control.titleRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 16.dp),
                                )
                                Switch(
                                    checked = entry.enabled,
                                    enabled = entry.control != ReaderDockControl.Settings,
                                    onCheckedChange = { checked ->
                                        val current = entries.indexOfFirst { it.control == entry.control }
                                        entries[current] = entry.copy(enabled = checked)
                                        save()
                                    },
                                )
                                Spacer(Modifier.width(12.dp))
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.DragHandle,
                                    contentDescription = null,
                                    modifier = Modifier.draggableHandle(),
                                )
                            }
                        }
                    }
                }

                // The slider is not a button
                val buttons = entries.count { it.enabled && it.control != ReaderDockControl.Slider }
                if (buttons > 6) {
                    item(key = "warning") {
                        Text(
                            text = stringResource(KMR.strings.reader_dock_crowded),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        if (showReset) {
            AlertDialog(
                onDismissRequest = { showReset = false },
                title = { Text(text = stringResource(MR.strings.action_reset)) },
                text = { Text(text = stringResource(KMR.strings.reader_dock_reset_confirm)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            preference.delete()
                            showReset = false
                        },
                    ) {
                        Text(text = stringResource(MR.strings.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReset = false }) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                },
            )
        }
    }
}
