package mango.look

import androidx.compose.runtime.staticCompositionLocalOf

/** "Classic Redesign UI" (Settings > Appearance): flat title bars and plain tabs instead of gradient and chips. */
val LocalClassicDesign = staticCompositionLocalOf { false }
