package eu.kanade.presentation.more

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import eu.kanade.presentation.components.LocalOldUi
import eu.kanade.presentation.components.toolbarFadeColor
import eu.kanade.presentation.components.cardContainerColor
import eu.kanade.presentation.components.topBarGradient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.widget.SwitchPreferenceWidget
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import eu.kanade.tachiyomi.util.system.openInBrowser
import exh.pref.DelegateSourcePreferences
import exh.source.ExhPreferences
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.TextButton
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    // SY -->
    showNavRecents: Boolean, // Mango
    // SY <--
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickSettings: () -> Unit,
    onClickAbout: () -> Unit,
    onClickBatchAdd: () -> Unit,
    onClickUpdates: () -> Unit,
    onClickHistory: () -> Unit,
    // KMK -->
    onClickLibraryUpdateErrors: () -> Unit,
    // KMK <--
) {
    val uriHandler = LocalUriHandler.current
    // SY -->
    val exhPreferences = remember { Injekt.get<ExhPreferences>() }
    val delegateSourcePreferences = remember { Injekt.get<DelegateSourcePreferences>() }
    // SY <--

    val oldUi = LocalOldUi.current // Mango

    Scaffold(
        // KMK -->
        topBar = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                    .topBarGradient(
                        toolbarFadeColor(),
                        maxAlpha = 0.95f,
                        extend = 28.dp,
                        hold = true,
                        steps = 16,
                        smoother = true,
                        // Mango: flat with "Use old UI", there is no bar to round off
                        tailProgress = { if (oldUi) 0f else 1f },
                        scrolledColor = if (oldUi) toolbarFadeColor() else null,
                    ),
            )
        },
        // KMK <--
    ) { contentPadding ->
        ScrollbarLazyColumn(
            // KMK: use contentPadding as preferable padding for ScrollbarLazyColumn when not using stickyHeader
            contentPadding = contentPadding,
        ) {
            item {
                LogoHeader()
            }
            // KMK -->
            cardSection(
                buildList<@Composable () -> Unit> {
                    add {
                        SwitchPreferenceWidget(
                            title = stringResource(MR.strings.label_downloaded_only),
                            subtitle = stringResource(MR.strings.downloaded_only_summary),
                            icon = MaterialSymbols.Rounded.CloudOff,
                            checked = downloadedOnly,
                            onCheckedChanged = onDownloadedOnlyChange,
                        )
                    }
                    add {
                        SwitchPreferenceWidget(
                            title = stringResource(MR.strings.pref_incognito_mode),
                            subtitle = stringResource(MR.strings.pref_incognito_mode_summary),
                            icon = rememberAnimatedVectorPainter(
                                AnimatedImageVector.animatedVectorResource(R.drawable.anim_incognito),
                                incognitoMode,
                            ),
                            checked = incognitoMode,
                            onCheckedChanged = onIncognitoModeChange,
                        )
                    }
                },
            )

            item { Spacer(Modifier.height(14.dp)) }

            cardSection(
                buildList<@Composable () -> Unit> {
                    // SY -->
                    if (!showNavRecents) {
                        add {
                            TextPreferenceWidget(
                                title = stringResource(MR.strings.label_recent_updates),
                                icon = MaterialSymbols.Rounded.NewReleases,
                                onPreferenceClick = onClickUpdates,
                            )
                        }
                    }
                    if (!showNavRecents) {
                        add {
                            TextPreferenceWidget(
                                title = stringResource(MR.strings.label_recent_manga),
                                icon = MaterialSymbols.Rounded.History,
                                onPreferenceClick = onClickHistory,
                            )
                        }
                    }
                    // SY <--
                    add {
                        val downloadQueueState = downloadQueueStateProvider()
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.label_download_queue),
                            subtitle = when (downloadQueueState) {
                                DownloadQueueState.Stopped -> null
                                is DownloadQueueState.Paused -> {
                                    val pending = downloadQueueState.pending
                                    if (pending == 0) {
                                        stringResource(MR.strings.paused)
                                    } else {
                                        "${stringResource(MR.strings.paused)} • ${
                                            pluralStringResource(
                                                MR.plurals.download_queue_summary,
                                                count = pending,
                                                pending,
                                            )
                                        }"
                                    }
                                }
                                is DownloadQueueState.Downloading -> {
                                    val pending = downloadQueueState.pending
                                    pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
                                }
                            },
                            icon = MaterialSymbols.Rounded.Download,
                            onPreferenceClick = onClickDownloadQueue,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.categories),
                            icon = MaterialSymbols.AutoMirroredRounded.Label,
                            onPreferenceClick = onClickCategories,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.label_stats),
                            icon = MaterialSymbols.Rounded.QueryStats,
                            onPreferenceClick = onClickStats,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(KMR.strings.option_label_library_update_errors),
                            icon = MaterialSymbols.Rounded.NewReleases,
                            onPreferenceClick = onClickLibraryUpdateErrors,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.label_data_storage),
                            icon = MaterialSymbols.Rounded.Storage,
                            onPreferenceClick = onClickDataAndStorage,
                        )
                    }
                    // SY -->
                    if (exhPreferences.isHentaiEnabled.get() || delegateSourcePreferences.delegateSources.get()) {
                        add {
                            TextPreferenceWidget(
                                title = stringResource(SYMR.strings.eh_batch_add),
                                icon = MaterialSymbols.AutoMirroredRounded.PlaylistAdd,
                                onPreferenceClick = onClickBatchAdd,
                            )
                        }
                    }
                    // SY <--
                },
            )

            item { Spacer(Modifier.height(14.dp)) }

            cardSection(
                buildList<@Composable () -> Unit> {
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.label_settings),
                            icon = MaterialSymbols.Rounded.Settings,
                            onPreferenceClick = onClickSettings,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.pref_category_about),
                            icon = MaterialSymbols.Rounded.Info,
                            onPreferenceClick = onClickAbout,
                        )
                    }
                    add {
                        TextPreferenceWidget(
                            title = stringResource(MR.strings.label_help),
                            icon = MaterialSymbols.AutoMirroredRounded.Help,
                            onPreferenceClick = { uriHandler.openUri(Constants.URL_HELP) },
                        )
                    }
                },
            )
            // KMK <--

        }
    }
}

// KMK -->
private fun LazyListScope.cardSection(entries: List<@Composable () -> Unit>) {
    itemsIndexed(entries) { i, entry ->
        val big = 24.dp
        val small = 4.dp
        val first = i == 0
        val last = i == entries.lastIndex
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .padding(bottom = if (last) 0.dp else 2.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = if (first) big else small,
                        topEnd = if (first) big else small,
                        bottomStart = if (last) big else small,
                        bottomEnd = if (last) big else small,
                    ),
                )
                .background(cardContainerColor()),
        ) {
            entry()
        }
    }
}

@Composable
fun Sponsor() {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(
            onClick = { context.openInBrowser(Constants.SPONSOR) },
            modifier = Modifier
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.small,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MaterialSymbols.RoundedFilled.Favorite,
                    contentDescription = stringResource(KMR.strings.sponsor_me),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(KMR.strings.sponsor_me),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SponsorPreview() {
    TachiyomiPreviewTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.dp,
        ) {
            Sponsor()
        }
    }
}
// KMK <--
