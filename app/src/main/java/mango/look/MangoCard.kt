package mango.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

private val Outer = 24.dp
private val Inner = 4.dp

/** One row of a grouped card: large corners at the ends of the group, small ones between its rows. */
@Composable
fun Modifier.mangoCard(
    first: Boolean,
    last: Boolean,
    // No gap and square corners towards the row above / below
    joinedTop: Boolean = false,
    joinedBottom: Boolean = false,
): Modifier {
    val colors = MaterialTheme.colorScheme
    // The surface container of many themes is almost the page colour, so it is moved a little towards the text colour
    val color = lerp(colors.surfaceContainerHigh, colors.onSurface, 0.07f)
    val top = if (joinedTop) 0.dp else if (first) Outer else Inner
    val bottom = if (joinedBottom) 0.dp else if (last) Outer else Inner
    return this
        .padding(start = 12.dp, end = 12.dp, bottom = if (joinedBottom) 0.dp else if (last) 8.dp else 2.dp)
        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom))
        .background(color)
}
