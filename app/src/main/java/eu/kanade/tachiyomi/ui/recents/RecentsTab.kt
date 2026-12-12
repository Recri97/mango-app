package eu.kanade.tachiyomi.ui.recents

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.LocalRecents
import eu.kanade.presentation.components.LocalRecentsTitle
import eu.kanade.presentation.components.LocalToolbarGradient
import eu.kanade.presentation.components.RecentsHost
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.download.DownloadQueueScreen
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// Mango -->
/**
 * One nav tab for Updates and History: the same two screens, with a switch in the top bar.
 * Replaces the two separate tabs while "Merge Updates and History" is on (Settings > Appearance).
 */
data object RecentsTab : Tab {
    @Suppress("unused")
    private fun readResolve(): Any = RecentsTab

    const val MODE_UPDATES = "updates"
    const val MODE_HISTORY = "history"

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            return TabOptions(
                index = 1u,
                title = stringResource(KMR.strings.label_recents),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(DownloadQueueScreen)
    }

    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        val prefs = remember { Injekt.get<UiPreferences>() }
        val merged by remember { prefs.mergeUpdatesHistory.asState(scope) }
        val showUpdates by remember { prefs.showNavUpdates.asState(scope) }
        val showHistory by remember { prefs.showNavHistory.asState(scope) }
        return merged && (showUpdates || showHistory)
    }

    @Composable
    override fun Content() {
        val modePref = remember { Injekt.get<UiPreferences>().recentsMode }
        val mode by modePref.collectAsState()
        val showHistory = mode == MODE_HISTORY

        CompositionLocalProvider(
            LocalRecents provides RecentsHost(
                showHistory = showHistory,
                onSelect = { modePref.set(if (it) MODE_HISTORY else MODE_UPDATES) },
            ),
            LocalRecentsTitle provides { AppBarTitle(stringResource(KMR.strings.label_recents)) },
            // The floating tabs bring their own gradient together with the toolbar's
            LocalToolbarGradient provides false,
        ) {
            if (showHistory) {
                HistoryTab.Content()
            } else {
                UpdatesTab.Content()
            }
        }
    }
}
// Mango <--
