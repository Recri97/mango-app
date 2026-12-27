package eu.kanade.tachiyomi.ui.reader.viewer

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.annotation.IntRange
import android.view.LayoutInflater
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import eu.kanade.tachiyomi.R
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.isVisible
import com.google.android.material.progressindicator.CircularProgressIndicator
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.theme.TachiyomiTheme
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * A wrapper for [CircularProgressIndicator] that always rotates.
 *
 * By always rotating we give the feedback to the user that the application isn't 'stuck'.
 */
class ReaderProgressIndicator @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    // KMK -->
    @ColorInt private val seedColor: Int? = null,
    // KMK <--
) : AbstractComposeView(context, attrs, defStyleAttr) {

    init {
        layoutParams = FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
    }

    private var progress by mutableFloatStateOf(0f)

    @Composable
    override fun Content() {
        // KMK -->
        val uiPreferences = Injekt.get<UiPreferences>()
        val themeCoverBased = uiPreferences.themeCoverBased.get()
        // KMK <--
        TachiyomiTheme(
            // KMK -->
            seedColor = seedColor?.let { Color(seedColor) }.takeIf { themeCoverBased },
            // KMK <--
        ) {
            // KMK -->
            // Real Material 3 Expressive wavy indicator, configured like DropSauce's reader loader:
            // indeterminate until the page reports progress, then follows it.
            val primary = MaterialTheme.colorScheme.primary
            val trackColor = primary.copy(alpha = 0.2f).compositeOver(MaterialTheme.colorScheme.surface).toArgb()
            val value = progress
            AndroidView(
                factory = { ctx ->
                    LayoutInflater.from(ctx).inflate(R.layout.reader_progress_indicator, null, false) as CircularProgressIndicator
                },
                update = { bar ->
                    bar.setIndicatorColor(primary.toArgb())
                    bar.trackColor = trackColor // Mango: opaque, so the round ends do not show as two darker dots
                    if (value <= 0f) {
                        if (!bar.isIndeterminate) bar.isIndeterminate = true
                    } else {
                        if (bar.isIndeterminate) bar.isIndeterminate = false
                        bar.setProgressCompat((value * 100).roundToInt(), true)
                    }
                },
            )
            // KMK <--
        }
    }

    fun show() {
        isVisible = true
    }

    fun hide() {
        isVisible = false
    }

    fun setProgress(@IntRange(from = 0, to = 100) progress: Int) {
        this.progress = progress / 100f
    }
}
