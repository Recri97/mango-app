package mango.look

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Leading icon of a menu row, null keeps the row without one. */
fun mangoMenuIcon(icon: ImageVector?): (@Composable () -> Unit)? = icon?.let {
    { Icon(imageVector = it, contentDescription = null, modifier = Modifier.size(20.dp)) }
}
