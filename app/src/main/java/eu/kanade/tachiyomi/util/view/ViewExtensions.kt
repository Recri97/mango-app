@file:Suppress("NOTHING_TO_INLINE")

package eu.kanade.tachiyomi.util.view

import android.content.res.Resources
import android.graphics.Rect
import android.view.Gravity
import android.view.Menu
import android.view.MenuInflater
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListPopupWindow
import android.widget.TextView
import android.view.MenuItem
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.MenuRes
import androidx.appcompat.widget.PopupMenu
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.LocalOldUi
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.R
import tachiyomi.presentation.core.components.LocalFastScrollerTopInset
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// Mango -->
@Composable
fun rememberUseOldUi(): Boolean {
    val preference = remember { Injekt.get<UiPreferences>().useOldUi }
    val useOldUi by preference.collectAsState()
    return useOldUi
}
// Mango <--

inline fun ComponentActivity.setComposeContent(
    parent: CompositionContext? = null,
    crossinline content: @Composable () -> Unit,
) {
    setContent(parent) {
        TachiyomiTheme {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall,
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                LocalOldUi provides rememberUseOldUi(), // Mango
                // Mango: the scroll thumb starts below the rounded corner of the old UI title bar
                LocalFastScrollerTopInset provides if (rememberUseOldUi()) 16.dp else 0.dp,
            ) {
                content()
            }
        }
    }
}

fun ComposeView.setComposeContent(
    content: @Composable () -> Unit,
) {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        TachiyomiTheme {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall,
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                LocalOldUi provides rememberUseOldUi(), // Mango
                // Mango: the scroll thumb starts below the rounded corner of the old UI title bar
                LocalFastScrollerTopInset provides if (rememberUseOldUi()) 16.dp else 0.dp,
            ) {
                content()
            }
        }
    }
}

/**
 * Shows a popup menu on top of this view.
 *
 * @param menuRes menu items to inflate the menu with.
 * @param initMenu function to execute when the menu after is inflated.
 * @param onMenuItemClick function to execute when a menu item is clicked.
 */
inline fun View.popupMenu(
    @MenuRes menuRes: Int,
    noinline initMenu: (Menu.() -> Unit)? = null,
    noinline onMenuItemClick: MenuItem.() -> Unit,
): ListPopupWindow {
    // KMK --> coloured by hand with the Compose theme: the XML theme gave wrong colours
    val menu = PopupMenu(context, this).menu
    MenuInflater(context).inflate(menuRes, menu)
    if (initMenu != null) menu.initMenu()
    val items = (0 until menu.size()).map { menu.getItem(it) }.filter { it.isVisible }

    val density = resources.displayMetrics.density
    val popup = ListPopupWindow(context)
    popup.anchorView = this
    popup.isModal = true
    popup.setBackgroundDrawable(eu.kanade.presentation.theme.themedPopupBackground(context))
    popup.setDropDownGravity(Gravity.END)
    popup.width = (240 * density).toInt()
    popup.setAdapter(
        object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val tv = (convertView as? TextView) ?: TextView(parent.context).apply {
                    setPadding((16 * density).toInt(), 0, (16 * density).toInt(), 0)
                    minHeight = (48 * density).toInt()
                    gravity = Gravity.CENTER_VERTICAL
                    textSize = 16f
                }
                tv.text = items[position].title
                tv.setTextColor(eu.kanade.presentation.theme.ViewThemeColors.onSurface)
                return tv
            }
        },
    )
    popup.setOnItemClickListener { _, _, position, _ ->
        items[position].onMenuItemClick()
        popup.dismiss()
    }
    popup.show()
    // KMK <--
    return popup
}

fun View?.isVisibleOnScreen(): Boolean {
    if (this == null) {
        return false
    }
    if (!this.isShown) {
        return false
    }
    val actualPosition = Rect()
    this.getGlobalVisibleRect(actualPosition)
    val screen =
        Rect(0, 0, Resources.getSystem().displayMetrics.widthPixels, Resources.getSystem().displayMetrics.heightPixels)
    return actualPosition.intersect(screen)
}
