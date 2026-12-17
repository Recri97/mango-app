package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Mango -->
enum class RoundedCheckboxState { Unchecked, Checked, Excluded }

/**
 * 24dp checkbox with 6dp corners (the dialog mockups). Checked uses primary, "exclude" uses error.
 */
@Composable
fun RoundedCheckbox(
    state: RoundedCheckboxState,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(6.dp)
    val container by animateColorAsState(
        when (state) {
            RoundedCheckboxState.Unchecked -> Color.Transparent
            RoundedCheckboxState.Checked -> colors.primary
            RoundedCheckboxState.Excluded -> colors.error
        },
        label = "checkboxContainer",
    )
    val border by animateColorAsState(
        if (state == RoundedCheckboxState.Unchecked) colors.outline else Color.Transparent,
        label = "checkboxBorder",
    )
    Box(
        modifier = modifier
            .size(24.dp)
            .background(container, shape)
            .border(2.dp, border, shape)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            RoundedCheckboxState.Checked -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(18.dp),
            )
            RoundedCheckboxState.Excluded -> Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = colors.onError,
                modifier = Modifier.size(18.dp),
            )
            RoundedCheckboxState.Unchecked -> Unit
        }
    }
}
// Mango <--
