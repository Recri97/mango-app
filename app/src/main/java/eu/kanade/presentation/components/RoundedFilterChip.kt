package eu.kanade.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Mango -->
/** Filter chip of the sheets: the corner animates from a square-ish 8dp to fully round (24dp) when it is selected. */
@Composable
fun RoundedFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val corner = animateDpAsState(
        targetValue = if (selected) 24.dp else 8.dp,
        label = "chipCorner",
    ).value
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        shape = RoundedCornerShape(corner),
    )
}
// Mango <--
