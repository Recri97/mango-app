package mango.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import mango.look.MorphFilledTonalButton as FilledTonalButton // Mango:
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Switch, strength and reset of the blue light filter, like DropSauce's blue filter. */
@Composable
fun BlueLightSettings(preferences: ReaderPreferences) {
    val enabled by preferences.mangoBlueLight.collectAsState()
    CheckboxItem(
        label = stringResource(MR.strings.pref_blue_light_filter),
        checked = enabled,
        onClick = {
            // Not together with the custom color filter
            if (!enabled) preferences.colorFilter.set(false)
            preferences.mangoBlueLight.set(!enabled)
        },
    )
    if (!enabled) return

    val strength by preferences.mangoBlueLightStrength.collectAsState()
    SliderItem(
        value = strength,
        valueRange = 0..100,
        steps = 0,
        label = stringResource(MR.strings.pref_blue_light_filter_intensity),
        onChange = { preferences.mangoBlueLightStrength.set(it) },
        valueString = "$strength%",
        pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.End,
    ) {
        FilledTonalButton(
            onClick = { preferences.mangoBlueLightStrength.delete() },
            enabled = strength != preferences.mangoBlueLightStrength.defaultValue(),
        ) {
            Text(stringResource(MR.strings.action_reset))
        }
    }
}
