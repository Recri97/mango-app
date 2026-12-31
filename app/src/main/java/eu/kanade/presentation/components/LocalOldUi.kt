package eu.kanade.presentation.components

import androidx.compose.runtime.staticCompositionLocalOf

// Mango -->
/**
 * "Use old UI" (Settings > Appearance). Off (default): the gradient title bars and floating chips of Mango.
 * On: the solid title bars and tab rows of Komikku (filter chips stay as in Mango); content scrolled under a
 * title bar is cut with rounded top corners.
 * The manga details screen and the reader look the same either way.
 */
val LocalOldUi = staticCompositionLocalOf { false }
// Mango <--
