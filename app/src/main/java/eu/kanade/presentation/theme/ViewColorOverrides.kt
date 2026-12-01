package eu.kanade.presentation.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.view.View
import android.view.ViewGroup
import android.content.res.ColorStateList
import android.widget.Button
import android.widget.CheckedTextView
import android.widget.CompoundButton
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import com.google.android.material.color.ColorResourcesOverride
import com.google.android.material.R as MaterialR

/**
 * Colours of a Compose [ColorScheme] for View based screens (extension settings), in the order of
 * [VIEW_COLOR_RESOURCES]. The Views read their colours from the activity theme, which does not know about
 * themes that are generated in Compose (dynamic colours below Android 12, custom theme colours), so
 * they ended up in the default blue.
 */
fun ColorScheme.toViewColors(): IntArray = intArrayOf(
    primary.toArgb(),
    onPrimary.toArgb(),
    inversePrimary.toArgb(),
    primaryContainer.toArgb(),
    onPrimaryContainer.toArgb(),
    secondary.toArgb(),
    onSecondary.toArgb(),
    secondaryContainer.toArgb(),
    onSecondaryContainer.toArgb(),
    tertiary.toArgb(),
    onTertiary.toArgb(),
    tertiaryContainer.toArgb(),
    onTertiaryContainer.toArgb(),
    background.toArgb(),
    onBackground.toArgb(),
    surface.toArgb(),
    onSurface.toArgb(),
    surfaceVariant.toArgb(),
    onSurfaceVariant.toArgb(),
    inverseSurface.toArgb(),
    inverseOnSurface.toArgb(),
    outline.toArgb(),
)

// (dark, light) dynamic colour resources, same order as toViewColors()
private val VIEW_COLOR_RESOURCES: List<Pair<Int, Int>> = listOf(
    MaterialR.color.m3_sys_color_dynamic_dark_primary to MaterialR.color.m3_sys_color_dynamic_light_primary,
    MaterialR.color.m3_sys_color_dynamic_dark_on_primary to MaterialR.color.m3_sys_color_dynamic_light_on_primary,
    MaterialR.color.m3_sys_color_dynamic_dark_inverse_primary to MaterialR.color.m3_sys_color_dynamic_light_inverse_primary,
    MaterialR.color.m3_sys_color_dynamic_dark_primary_container to MaterialR.color.m3_sys_color_dynamic_light_primary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_on_primary_container to MaterialR.color.m3_sys_color_dynamic_light_on_primary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_secondary to MaterialR.color.m3_sys_color_dynamic_light_secondary,
    MaterialR.color.m3_sys_color_dynamic_dark_on_secondary to MaterialR.color.m3_sys_color_dynamic_light_on_secondary,
    MaterialR.color.m3_sys_color_dynamic_dark_secondary_container to MaterialR.color.m3_sys_color_dynamic_light_secondary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_on_secondary_container to MaterialR.color.m3_sys_color_dynamic_light_on_secondary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_tertiary to MaterialR.color.m3_sys_color_dynamic_light_tertiary,
    MaterialR.color.m3_sys_color_dynamic_dark_on_tertiary to MaterialR.color.m3_sys_color_dynamic_light_on_tertiary,
    MaterialR.color.m3_sys_color_dynamic_dark_tertiary_container to MaterialR.color.m3_sys_color_dynamic_light_tertiary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_on_tertiary_container to MaterialR.color.m3_sys_color_dynamic_light_on_tertiary_container,
    MaterialR.color.m3_sys_color_dynamic_dark_background to MaterialR.color.m3_sys_color_dynamic_light_background,
    MaterialR.color.m3_sys_color_dynamic_dark_on_background to MaterialR.color.m3_sys_color_dynamic_light_on_background,
    MaterialR.color.m3_sys_color_dynamic_dark_surface to MaterialR.color.m3_sys_color_dynamic_light_surface,
    MaterialR.color.m3_sys_color_dynamic_dark_on_surface to MaterialR.color.m3_sys_color_dynamic_light_on_surface,
    MaterialR.color.m3_sys_color_dynamic_dark_surface_variant to MaterialR.color.m3_sys_color_dynamic_light_surface_variant,
    MaterialR.color.m3_sys_color_dynamic_dark_on_surface_variant to MaterialR.color.m3_sys_color_dynamic_light_on_surface_variant,
    MaterialR.color.m3_sys_color_dynamic_dark_inverse_surface to MaterialR.color.m3_sys_color_dynamic_light_inverse_surface,
    MaterialR.color.m3_sys_color_dynamic_dark_inverse_on_surface to MaterialR.color.m3_sys_color_dynamic_light_inverse_on_surface,
    MaterialR.color.m3_sys_color_dynamic_dark_outline to MaterialR.color.m3_sys_color_dynamic_light_outline,
)

/**
 * Overrides the Material dynamic colour resources of [context] with [colors] (from [toViewColors]), so a
 * theme overlay that reads them gives the same colours as the Compose theme.
 *
 * @return true when the override was applied (Android 11+), false when it is not possible
 */
fun applyViewColors(context: Context, colors: IntArray): Boolean {
    if (colors.size != VIEW_COLOR_RESOURCES.size) return false
    val override = ColorResourcesOverride.getInstance() ?: return false
    val map = HashMap<Int, Int>()
    VIEW_COLOR_RESOURCES.forEachIndexed { index, (dark, light) ->
        map[dark] = colors[index]
        map[light] = colors[index]
    }
    return override.applyIfPossible(context, map)
}

/** Theme overlay that maps the Material theme attributes to the dynamic colour resources. */
val VIEW_COLORS_THEME_OVERLAY: Int = MaterialR.style.ThemeOverlay_Material3_DynamicColors_DayNight

/**
 * Makes the Views of the activity (popup menus, preference dialogs, ...) follow the Compose [scheme].
 *
 * The tachiyomi_* colours cannot be overridden reliably (their night variants always win), so this
 * overrides the Material dynamic colour resources (which are not day/night qualified) and then
 * re-applies the dynamic colours theme overlay on the activity theme so the theme reads them.
 *
 * @return true when the override was applied (Android 11+), false when it is not possible
 */
fun applyActivityViewColors(context: Context, scheme: ColorScheme): Boolean {
    var c: Context? = context
    while (c is ContextWrapper && c !is Activity) c = c.baseContext
    updateViewThemeColors(scheme)
    val activity = c as? Activity ?: return false
    val override = ColorResourcesOverride.getInstance() ?: return false

    val map = HashMap<Int, Int>()
    VIEW_COLOR_RESOURCES.forEachIndexed { index, (dark, light) ->
        val color = scheme.toViewColors()[index]
        map[dark] = color
        map[light] = color
    }
    fun both(dark: Int, light: Int, color: Int) {
        map[dark] = color
        map[light] = color
    }
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_surface_container_lowest,
        MaterialR.color.m3_sys_color_dynamic_light_surface_container_lowest,
        scheme.surfaceContainerLowest.toArgb(),
    )
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_surface_container_low,
        MaterialR.color.m3_sys_color_dynamic_light_surface_container_low,
        scheme.surfaceContainerLow.toArgb(),
    )
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_surface_container,
        MaterialR.color.m3_sys_color_dynamic_light_surface_container,
        scheme.surfaceContainer.toArgb(),
    )
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_surface_container_high,
        MaterialR.color.m3_sys_color_dynamic_light_surface_container_high,
        scheme.surfaceContainerHigh.toArgb(),
    )
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_surface_container_highest,
        MaterialR.color.m3_sys_color_dynamic_light_surface_container_highest,
        scheme.surfaceContainerHighest.toArgb(),
    )
    both(
        MaterialR.color.m3_sys_color_dynamic_dark_outline_variant,
        MaterialR.color.m3_sys_color_dynamic_light_outline_variant,
        scheme.outlineVariant.toArgb(),
    )

    val applied = override.applyIfPossible(activity, map)
    if (applied) activity.theme.applyStyle(VIEW_COLORS_THEME_OVERLAY, true)
    return applied
}

/** Colours of the current Compose theme for Views that cannot read them from the XML theme. */
object ViewThemeColors {
    @Volatile var ready = false
    @Volatile var surface = 0xFF2B2930.toInt()
    @Volatile var onSurface = 0xFFE6E0E9.toInt()
    @Volatile var primary = 0xFFD0BCFF.toInt()
}

/** Plain copy of the colours for Views that are coloured by hand (popup menu, preference dialogs). */
fun updateViewThemeColors(scheme: ColorScheme) {
    ViewThemeColors.surface = scheme.surfaceContainerHigh.toArgb()
    ViewThemeColors.onSurface = scheme.onSurface.toArgb()
    ViewThemeColors.primary = scheme.primary.toArgb()
    ViewThemeColors.ready = true
}

private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** Rounded background in the theme's surface colour, with the usual dialog margin. */
fun themedPopupBackground(context: Context, radiusDp: Int = 24, insetDp: Int = 0): Drawable {
    val shape = GradientDrawable().apply {
        setColor(ViewThemeColors.surface)
        cornerRadius = context.dp(radiusDp).toFloat()
    }
    return if (insetDp > 0) InsetDrawable(shape, context.dp(insetDp)) else shape
}

private fun View.clearPanelBackgrounds(isRoot: Boolean = true) {
    // Panels, title and list paint their own light "card" backgrounds; buttons keep their ripple.
    if (!isRoot && this !is Button && background != null) background = null
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).clearPanelBackgrounds(false)
}

private fun View.tintTexts(text: Int, accent: Int) {
    if (this is TextView) {
        // Buttons get the accent colour, everything else the normal text colour
        setTextColor(if (this is Button) accent else text)
    }
    // Radio button / check box: accent when selected, normal text colour otherwise
    val controlTint = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(accent, text),
    )
    if (this is CheckedTextView) {
        checkMarkTintList = controlTint
        // Some layouts draw the indicator as a compound drawable instead of a check mark
        compoundDrawableTintList = controlTint
    }
    if (this is CompoundButton) {
        buttonTintList = controlTint
    }
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).tintTexts(text, accent)
}

/**
 * Colours the preference dialogs (list / multi select / text) of a screen by hand with the Compose theme,
 * because their activity based theme can show the wrong (light) colours.
 */
fun FragmentManager.themePreferenceDialogs(owner: Fragment) {
    val callbacks = object : FragmentManager.FragmentLifecycleCallbacks() {
        override fun onFragmentStarted(fm: FragmentManager, f: Fragment) {
            if (f !is PreferenceDialogFragmentCompat || !ViewThemeColors.ready) return
            val dialog = f.dialog ?: return
            val window = dialog.window ?: return
            val ctx = f.requireContext()
            val decor = window.decorView
            // The panels of the dialog (title, list, buttons) paint their own light "card"
            // backgrounds: remove them and colour the window itself.
            decor.clearPanelBackgrounds()
            window.setBackgroundDrawable(themedPopupBackground(ctx, radiusDp = 28, insetDp = 16))
            val apply = {
                // List items get their own (light) background when they are created or recycled
                decor.clearPanelBackgrounds()
                decor.tintTexts(ViewThemeColors.onSurface, ViewThemeColors.primary)
            }
            apply()
            // List items are created lazily while scrolling
            decor.viewTreeObserver.addOnGlobalLayoutListener { apply() }
        }
    }
    registerFragmentLifecycleCallbacks(callbacks, false)
    owner.viewLifecycleOwner.lifecycle.addObserver(
        object : DefaultLifecycleObserver {
            override fun onDestroy(o: LifecycleOwner) {
                unregisterFragmentLifecycleCallbacks(callbacks)
            }
        },
    )
}
