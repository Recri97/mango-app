package mango.look

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/** Extra room above the fast scroll thumb, so that the rounded corners of the classic design do not cover it. */
val LocalScrollThumbInset = compositionLocalOf { 0.dp }
