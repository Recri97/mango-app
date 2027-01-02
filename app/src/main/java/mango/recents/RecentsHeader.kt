package mango.recents

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import mango.look.LocalToolbarGradient
import mango.look.mangoClassicCorners
import mango.look.mangoTopBarGradient
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/** What a page of the merged Recents tab adds to its own title bar. */
class RecentsHeader(
    /** Holds the title bar and chips still while the pages swipe. */
    val modifier: Modifier,
    val chips: @Composable () -> Unit,
    val onSelecting: (Boolean) -> Unit,
)

val LocalRecentsHeader = staticCompositionLocalOf<RecentsHeader?> { null }

/** Title bar of a screen which can be a Recents page. [toolbar] gets the shared title, null outside Recents. */
@Composable
fun RecentsTopBar(
    scrollBehavior: TopAppBarScrollBehavior?,
    selecting: Boolean = false,
    toolbar: @Composable (recentsTitle: String?) -> Unit,
) {
    val header = LocalRecentsHeader.current
    if (header == null) {
        toolbar(null)
        return
    }
    LaunchedEffect(selecting) { header.onSelecting(selecting) }
    Column {
        Column(modifier = header.modifier.mangoTopBarGradient(scrollBehavior, corners = false)) {
            CompositionLocalProvider(LocalToolbarGradient provides false) {
                toolbar(stringResource(MR.strings.label_recents))
            }
            header.chips()
        }
        // Not held still like the bar, so the corners move with the page during a swipe
        Spacer(Modifier.fillMaxWidth().mangoClassicCorners(scrollBehavior))
    }
}
