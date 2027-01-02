package mango.look

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/** Room the floating navigation bar takes at the bottom of the screen, 0 where there is none. */
val LocalFloatingNavInset = compositionLocalOf { 0.dp }
