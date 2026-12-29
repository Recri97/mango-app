package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mikepenz.markdown.model.State
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import mihon.icons.materialsymbols.MaterialSymbols
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ComingUpdatesScreen(
    versionName: String,
    releaseNotes: State,
    onOpenInBrowser: () -> Unit,
    onRejectUpdate: () -> Unit,
    onAcceptUpdate: () -> Unit,
) {
    ReleaseNotesInfoScreen(
        headingText = stringResource(KMR.strings.update_check_notification_preview_available),
        subtitleText = stringResource(SYMR.strings.latest_, versionName),
        acceptText = stringResource(KMR.strings.update_check_try_now),
        onAcceptClick = onAcceptUpdate,
        rejectText = stringResource(MR.strings.action_not_now),
        onRejectClick = onRejectUpdate,
        releaseNotes = releaseNotes,
        onOpenInBrowser = onOpenInBrowser,
    )
}

@PreviewLightDark
@Composable
private fun ComingUpdatesScreenPreview() {
    TachiyomiPreviewTheme {
        ComingUpdatesScreen(
            versionName = "v0.99.9",
            releaseNotes = rememberReleaseNotesState(
                """
                ## Yay
                Foobar

                ### More info
                [komikku-app/komikku@23d862d17...48fb4a2e6](https://github.com/komikku-app/komikku/compare/23d862d17...48fb4a2e6)
                - Hello ([@cuong-tran](@https://github.com/cuong-tran))
                - World
                """,
            ),
            onOpenInBrowser = {},
            onRejectUpdate = {},
            onAcceptUpdate = {},
        )
    }
}
