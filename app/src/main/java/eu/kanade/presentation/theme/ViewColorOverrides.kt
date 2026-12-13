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
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.unit.dp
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
    // Mango: floating-UI colours (popup panel, outline) and the grouped card colour
    @Volatile var popup = 0xFF2B2930.toInt()
    @Volatile var outline = 0xFF49454F.toInt()
    @Volatile var card = 0xFF2B2930.toInt()
    @Volatile var rowBg = 0xFF141218.toInt()
}

/** Plain copy of the colours for Views that are coloured by hand (popup menu, preference dialogs). */
fun updateViewThemeColors(scheme: ColorScheme) {
    ViewThemeColors.surface = scheme.surfaceContainerHigh.toArgb()
    ViewThemeColors.onSurface = scheme.onSurface.toArgb()
    ViewThemeColors.primary = scheme.primary.toArgb()
    ViewThemeColors.popup = scheme.surfaceColorAtElevation(3.dp).toArgb()
    ViewThemeColors.outline = scheme.outlineVariant.toArgb()
    ViewThemeColors.card = androidx.compose.ui.graphics.lerp(
        scheme.surfaceContainerHigh,
        scheme.onSurface,
        0.07f,
    ).toArgb()
    ViewThemeColors.rowBg = scheme.background.toArgb()
    ViewThemeColors.ready = true
}

private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** Rounded background in the theme's surface colour, with the usual dialog margin. */
fun themedPopupBackground(context: Context, radiusDp: Int = 24, insetDp: Int = 0): Drawable {
    val shape = GradientDrawable().apply {
        // Mango: same panel colour and 1dp outline as the floating Compose menus
        setColor(ViewThemeColors.popup)
        setStroke(context.dp(1).coerceAtLeast(1), ViewThemeColors.outline)
        cornerRadius = context.dp(radiusDp).toFloat()
    }
    return if (insetDp > 0) InsetDrawable(shape, context.dp(insetDp)) else shape
}

private fun View.clearPanelBackgrounds(isRoot: Boolean = true) {
    // Panels, title and list paint their own light "card" backgrounds; buttons keep their ripple.
    // Mango: rows of a list dialog get their own rounded card background (see styleDialogListRows)
    if (!isRoot && this !is Button && background != null && parent !is android.widget.ListView) background = null
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).clearPanelBackgrounds(false)
}

// Mango -->
private class DialogRowBackground(val key: Int, radii: FloatArray) : GradientDrawable() {
    init {
        setColor(ViewThemeColors.rowBg)
        cornerRadii = radii
    }
}

/** Grouped card rows (16dp outer, 4dp inner corners, 2dp gap) for the list of a preference dialog. */
private fun View.styleDialogListRows() {
    if (this is android.widget.ListView && adapter != null) {
        val d = resources.displayMetrics.density
        val gap = (2 * d).toInt()
        if (dividerHeight != gap) {
            divider = android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            dividerHeight = gap
        }
        val count = adapter.count
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val position = firstVisiblePosition + i
            val first = position == 0
            val last = position == count - 1
            val key = (if (first) 1 else 0) + (if (last) 2 else 0)
            val current = child.background
            if (current is DialogRowBackground && current.key == key) continue
            val outer = 16 * d
            val inner = 4 * d
            val top = if (first) outer else inner
            val bottom = if (last) outer else inner
            child.background = DialogRowBackground(
                key,
                floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom),
            )
        }
        return
    }
    if (this is ViewGroup) for (i in 0 until childCount) getChildAt(i).styleDialogListRows()
}
// Mango <--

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
                decor.styleDialogListRows()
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

// Mango -->
/**
 * Draws the grouped card background (big corners on the first/last row of a group, small ones in
 * between, 2dp gap, 8dp side margin) behind the rows of a RecyclerView, like [cardItemModifier] does
 * for Compose lists. [isCard] tells which adapter positions are card rows (headers are not).
 */
class CardItemDecoration(
    private val gapDp: Int = 2,
    private val isCard: (position: Int) -> Boolean,
) : androidx.recyclerview.widget.RecyclerView.ItemDecoration() {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val path = android.graphics.Path()

    override fun getItemOffsets(
        outRect: android.graphics.Rect,
        view: View,
        parent: androidx.recyclerview.widget.RecyclerView,
        state: androidx.recyclerview.widget.RecyclerView.State,
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position >= 0 && isCard(position)) {
            outRect.bottom = (gapDp * parent.resources.displayMetrics.density).toInt()
        }
    }

    override fun onDraw(
        canvas: android.graphics.Canvas,
        parent: androidx.recyclerview.widget.RecyclerView,
        state: androidx.recyclerview.widget.RecyclerView.State,
    ) {
        val density = parent.resources.displayMetrics.density
        val big = 24 * density
        val small = 4 * density
        val margin = 8 * density
        paint.color = ViewThemeColors.card
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position < 0 || !isCard(position)) continue
            val first = position == 0 || !isCard(position - 1)
            val last = !isCard(position + 1)
            val top = if (first) big else small
            val bottom = if (last) big else small
            val rect = android.graphics.RectF(
                margin,
                child.top + child.translationY,
                parent.width - margin,
                child.bottom + child.translationY,
            )
            path.reset()
            path.addRoundRect(
                rect,
                floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom),
                android.graphics.Path.Direction.CW,
            )
            canvas.drawPath(path, paint)
        }
    }
}

/**
 * Adds [CardItemDecoration] and gives every card row [extraSidePaddingDp] more inner padding on both
 * sides, so the text does not sit right at the card edge.
 */
fun androidx.recyclerview.widget.RecyclerView.addCardRows(
    extraSidePaddingDp: Int = 8,
    // Positive = more space above/below the row content inside the card, negative = less
    extraTopDp: Int = 0,
    extraBottomDp: Int = 0,
    gapDp: Int = 2,
    isCard: (position: Int) -> Boolean,
) {
    addItemDecoration(CardItemDecoration(gapDp, isCard))
    if (extraSidePaddingDp == 0 && extraTopDp == 0 && extraBottomDp == 0) return
    val density = resources.displayMetrics.density
    val extra = (extraSidePaddingDp * density).toInt()
    val extraTop = (extraTopDp * density).toInt()
    val extraBottom = (extraBottomDp * density).toInt()
    val padded = java.util.WeakHashMap<View, Boolean>()
    addOnChildAttachStateChangeListener(
        object : androidx.recyclerview.widget.RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                val position = getChildAdapterPosition(view)
                if (position < 0 || !isCard(position) || padded.containsKey(view)) return
                padded[view] = true
                view.setPaddingRelative(
                    view.paddingStart + extra,
                    (view.paddingTop + extraTop).coerceAtLeast(0),
                    view.paddingEnd + extra,
                    (view.paddingBottom + extraBottom).coerceAtLeast(0),
                )
            }

            override fun onChildViewDetachedFromWindow(view: View) = Unit
        },
    )
}
// Mango <--
