package eu.kanade.tachiyomi.util.system

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.View
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.TabletUiMode
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

private const val TABLET_UI_REQUIRED_SCREEN_WIDTH_DP = 720

// some tablets have screen width like 711dp = 1600px / 2.25
private const val TABLET_UI_MIN_SCREEN_WIDTH_PORTRAIT_DP = 700

// make sure icons on the nav rail fit
private const val TABLET_UI_MIN_SCREEN_WIDTH_LANDSCAPE_DP = 600

/** Width (dp) the layouts are designed for; narrower phones are scaled down a bit in "Auto" mode. */
private const val UI_SCALE_REFERENCE_WIDTH_DP = 424
private const val UI_SCALE_AUTO_MIN = 0.8f

/**
 * Applies the "Display size" preference by overriding the display density of this context:
 * 0 = automatic (by screen width), otherwise a percentage (80..130). 100 changes nothing.
 * Automatic only shrinks the layout: text keeps its size.
 */
fun Context.withUiScale(): Context {
    val percent = Injekt.get<UiPreferences>().uiScale.get()
    val configuration = resources.configuration
    val scale = if (percent <= 0) {
        if (configuration.smallestScreenWidthDp <= 0) {
            1f
        } else {
            (configuration.smallestScreenWidthDp / UI_SCALE_REFERENCE_WIDTH_DP.toFloat()).coerceIn(UI_SCALE_AUTO_MIN, 1f)
        }
    } else {
        percent.coerceIn(50, 200) / 100f
    }
    if (kotlin.math.abs(scale - 1f) < 0.01f || configuration.densityDpi <= 0) return this

    val override = Configuration(configuration)
    override.densityDpi = (configuration.densityDpi * scale).toInt()
    // sp follows density, so cancel the shrink for text
    if (percent <= 0) override.fontScale = configuration.fontScale / scale
    override.screenWidthDp = (configuration.screenWidthDp / scale).toInt()
    override.screenHeightDp = (configuration.screenHeightDp / scale).toInt()
    override.smallestScreenWidthDp = (configuration.smallestScreenWidthDp / scale).toInt()
    return createConfigurationContext(override)
}

fun Configuration.isTabletUi(): Boolean {
    return smallestScreenWidthDp >= TABLET_UI_REQUIRED_SCREEN_WIDTH_DP
}

// TODO: move the logic to `isTabletUi()` when main activity is rewritten in Compose
fun Context.prepareTabletUiContext(): Context {
    val configuration = resources.configuration
    val expected = when (Injekt.get<UiPreferences>().tabletUiMode.get()) {
        TabletUiMode.AUTOMATIC ->
            configuration.smallestScreenWidthDp >= when (configuration.orientation) {
                Configuration.ORIENTATION_PORTRAIT -> TABLET_UI_MIN_SCREEN_WIDTH_PORTRAIT_DP
                else -> TABLET_UI_MIN_SCREEN_WIDTH_LANDSCAPE_DP
            }
        TabletUiMode.ALWAYS -> true
        TabletUiMode.LANDSCAPE -> configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        TabletUiMode.NEVER -> false
    }
    if (configuration.isTabletUi() != expected) {
        val overrideConf = Configuration()
        overrideConf.setTo(configuration)
        overrideConf.smallestScreenWidthDp = if (expected) {
            overrideConf.smallestScreenWidthDp.coerceAtLeast(TABLET_UI_REQUIRED_SCREEN_WIDTH_DP)
        } else {
            overrideConf.smallestScreenWidthDp.coerceAtMost(TABLET_UI_REQUIRED_SCREEN_WIDTH_DP - 1)
        }
        return createConfigurationContext(overrideConf)
    }
    return this
}

/**
 * Returns true if current context is in night mode
 */
fun Context.isNightMode(): Boolean {
    return resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

/**
 * Checks whether if the device has a display cutout (i.e. notch, camera cutout, etc.).
 *
 * Only works on Android 9+.
 */
fun Activity.hasDisplayCutout(): Boolean {
    return window.decorView.hasDisplayCutout()
}

/**
 * Checks whether if the device has a display cutout (i.e. notch, camera cutout, etc.).
 *
 * Only works on Android 9+.
 */
fun View.hasDisplayCutout(): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && rootWindowInsets?.displayCutout != null
}

/**
 * Gets system's config_navBarNeedsScrim boolean flag added in Android 10, defaults to true.
 */
fun Context.isNavigationBarNeedsScrim(): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        InternalResourceHelper.getBoolean(this, "config_navBarNeedsScrim", true)
}
