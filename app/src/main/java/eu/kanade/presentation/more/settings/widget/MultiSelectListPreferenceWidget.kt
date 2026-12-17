package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.lazy.LazyColumn
import eu.kanade.presentation.components.AlertDialog
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.window.DialogProperties
import eu.kanade.presentation.more.settings.Preference
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MultiSelectListPreferenceWidget(
    preference: Preference.PreferenceItem.MultiSelectListPreference,
    values: Set<String>,
    onValuesChange: (Set<String>) -> Unit,
) {
    var isDialogShown by remember { mutableStateOf(false) }

    TextPreferenceWidget(
        title = preference.title,
        subtitle = preference.subtitleProvider(values, preference.entries),
        icon = preference.icon,
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        val selected = remember {
            preference.entries.keys
                .filter { values.contains(it) }
                .toMutableStateList()
        }
        AlertDialog(
            showCloseButton = false, // Mango
            onDismissRequest = { isDialogShown = false },
            title = { Text(text = preference.title) },
            text = {
                LazyColumn {
                    preference.entries.entries.forEachIndexed { index, current ->
                        item {
                            val isSelected = selected.contains(current.key)
                            val toggle = {
                                if (!isSelected) selected.add(current.key) else selected.remove(current.key)
                                Unit
                            }
                            // Mango: grouped option rows of the DropSauce style popup
                            eu.kanade.presentation.components.DialogOptionRow(
                                index = index,
                                count = preference.entries.size,
                                onClick = { toggle() },
                            ) {
                                eu.kanade.presentation.components.RoundedCheckbox(
                                    state = if (isSelected) {
                                        eu.kanade.presentation.components.RoundedCheckboxState.Checked
                                    } else {
                                        eu.kanade.presentation.components.RoundedCheckboxState.Unchecked
                                    },
                                )
                                Text(
                                    text = current.value,
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                                    color = if (isSelected) {
                                        androidx.compose.material3.MaterialTheme.colorScheme.primary
                                    } else {
                                        androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = androidx.compose.ui.Modifier.padding(start = 12.dp),
                                )
                            }
                        }
                    }
                }
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = true,
            ),
            confirmButton = {
                TextButton(
                    onClick = {
                        onValuesChange(selected.toMutableSet())
                        isDialogShown = false
                    },
                ) {
                    Text(text = stringResource(MR.strings.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { isDialogShown = false }) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}
