package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

internal abstract class BaseColorScheme {

    abstract val darkScheme: ColorScheme
    abstract val lightScheme: ColorScheme

    // Cannot be pure black as there's content scrolling behind it
    // https://m3.material.io/components/navigation-bar/guidelines#90615a71-607e-485e-9e09-778bfc080563
    private val surfaceContainer = Color(0xFF0C0C0C)
    private val surfaceContainerHigh = Color(0xFF131313)
    private val surfaceContainerHighest = Color(0xFF1B1B1B)

    /**
     * Dark-only themes (Doom, Matrix...) only define dark base colours, so their light scheme kept the
     * default (light) surface containers: light cards under white text, unreadable. When the containers do
     * not match the surface (one dark, one light), they are rebuilt from the surface and content colours.
     */
    private fun ColorScheme.withConsistentContainers(): ColorScheme {
        val surfaceIsDark = surface.luminance() < 0.5f
        val containerIsDark = surfaceContainerHigh.luminance() < 0.5f
        if (surfaceIsDark == containerIsDark) return this
        return copy(
            surfaceContainerLowest = surface,
            surfaceContainerLow = lerp(surface, onSurface, 0.04f),
            surfaceContainer = lerp(surface, onSurface, 0.07f),
            surfaceContainerHigh = lerp(surface, onSurface, 0.10f),
            surfaceContainerHighest = lerp(surface, onSurface, 0.13f),
        )
    }

    fun getColorScheme(
        isDark: Boolean,
        isAmoled: Boolean,
        overrideDarkSurfaceContainers: Boolean,
    ): ColorScheme {
        if (!isDark) return lightScheme.withConsistentContainers()

        val dark = darkScheme.withConsistentContainers()

        if (!isAmoled) return dark

        val amoledScheme = dark.copy(
            background = Color.Black,
            onBackground = Color.White,
            surface = Color.Black,
            onSurface = Color.White,
        )

        if (!overrideDarkSurfaceContainers) return amoledScheme

        return amoledScheme.copy(
            surfaceVariant = surfaceContainer, // Navigation bar background (ThemePrefWidget)
            surfaceContainerLowest = surfaceContainer,
            surfaceContainerLow = surfaceContainer,
            surfaceContainer = surfaceContainer, // Navigation bar background
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    }
}
