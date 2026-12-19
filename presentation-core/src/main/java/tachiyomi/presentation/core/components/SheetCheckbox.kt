package tachiyomi.presentation.core.components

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
import androidx.compose.ui.unit.dp

// Mango -->
enum class SheetCheckState { Unchecked, Checked, Excluded }

/** Same look as the app's RoundedCheckbox (24dp, 6dp corners), for the sheets built in presentation-core. */
@Composable
fun SheetCheckbox(
    state: SheetCheckState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(6.dp)
    val container by animateColorAsState(
        when (state) {
            SheetCheckState.Unchecked -> Color.Transparent
            SheetCheckState.Checked -> colors.primary
            SheetCheckState.Excluded -> colors.error
        },
        label = "sheetCheckboxContainer",
    )
    val border by animateColorAsState(
        if (state == SheetCheckState.Unchecked) colors.outline else Color.Transparent,
        label = "sheetCheckboxBorder",
    )
    Box(
        modifier = modifier
            .size(24.dp)
            .background(container, shape)
            .border(2.dp, border, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            SheetCheckState.Checked -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(18.dp),
            )
            SheetCheckState.Excluded -> Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = colors.onError,
                modifier = Modifier.size(18.dp),
            )
            SheetCheckState.Unchecked -> Unit
        }
    }
}
// Mango <--
