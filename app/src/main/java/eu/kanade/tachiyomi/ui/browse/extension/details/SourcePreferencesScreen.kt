package eu.kanade.tachiyomi.ui.browse.extension.details

import android.content.Context
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import androidx.preference.DialogPreference
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceFragmentCompat
import eu.kanade.presentation.theme.addCardRows
import androidx.preference.PreferenceScreen
import androidx.recyclerview.widget.RecyclerView
import androidx.preference.forEach
import androidx.preference.getOnBindEditTextListener
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.core.util.ifSourcesLoaded
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.LocalToolbarGradient
import eu.kanade.presentation.components.TopBarsScrim
import eu.kanade.presentation.components.rememberScrollFadeDistance
import eu.kanade.presentation.theme.VIEW_COLORS_THEME_OVERLAY
import eu.kanade.presentation.theme.applyViewColors
import eu.kanade.presentation.theme.themePreferenceDialogs
import eu.kanade.presentation.theme.toViewColors
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.formattedMessage
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.SharedPreferencesDataStore
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.sourcePreferences
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.widget.TachiyomiTextInputEditText.Companion.setIncognito
import exh.log.xLogE
import exh.source.EnhancedHttpSource
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.screens.LoadingScreen
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class SourcePreferencesScreen(val sourceId: Long) : Screen() {

    @Composable
    override fun Content() {
        if (!ifSourcesLoaded()) {
            LoadingScreen()
            return
        }

        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        // The preference Views read their colours from the activity theme, so hand them the Compose colours
        val viewColors = MaterialTheme.colorScheme.toViewColors()
        val density = LocalDensity.current

        Scaffold(
            topBar = {
                // The gradient is drawn below, over the list that scrolls under the title bar
                CompositionLocalProvider(LocalToolbarGradient provides false) {
                    AppBar(
                        title = Injekt.get<SourceManager>().getOrStub(sourceId).toString(),
                        navigateUp = navigator::pop,
                        scrollBehavior = it,
                    )
                }
            },
        ) { contentPadding ->
            val topPadding = contentPadding.calculateTopPadding()
            val topPx = with(density) { topPadding.roundToPx() }
            val bottomPx = with(density) { contentPadding.calculateBottomPadding().roundToPx() }
            Box(modifier = Modifier.fillMaxSize()) {
                FragmentContainer(
                    fragmentManager = (context as FragmentActivity).supportFragmentManager,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    add(it, SourcePreferencesFragment.getInstance(sourceId, viewColors, topPx, bottomPx), null)
                }
                // Mango: no gradient over the first rows before the list is scrolled
                val fadeDistance = rememberScrollFadeDistance()
                TopBarsScrim(
                    height = topPadding,
                    modifier = Modifier.align(Alignment.TopCenter),
                    tailProgress = { (SourcePreferencesFragment.scrolledPx / fadeDistance).coerceIn(0f, 1f) },
                )
            }
        }
    }

    /**
     * From https://stackoverflow.com/questions/60520145/fragment-container-in-jetpack-compose/70817794#70817794
     */
    @Composable
    private fun FragmentContainer(
        fragmentManager: FragmentManager,
        modifier: Modifier = Modifier,
        commit: FragmentTransaction.(containerId: Int) -> Unit,
    ) {
        val containerId by rememberSaveable {
            mutableIntStateOf(View.generateViewId())
        }
        var initialized by rememberSaveable { mutableStateOf(false) }
        AndroidView(
            modifier = modifier,
            factory = { context ->
                FragmentContainerView(context)
                    .apply { id = containerId }
            },
            update = { view ->
                if (!initialized) {
                    fragmentManager.commit { commit(view.id) }
                    initialized = true
                } else {
                    fragmentManager.onContainerAvailable(view)
                }
            },
        )
    }

    /** Access to package-private method in FragmentManager through reflection */
    private fun FragmentManager.onContainerAvailable(view: FragmentContainerView) {
        val method = FragmentManager::class.java.getDeclaredMethod(
            "onContainerAvailable",
            FragmentContainerView::class.java,
        )
        method.isAccessible = true
        method.invoke(this, view)
    }
}

class SourcePreferencesFragment : PreferenceFragmentCompat() {

    private var themedContext: Pair<Context, Context>? = null

    override fun getContext(): Context? {
        val superCtx = super.getContext() ?: return null
        themedContext?.let { (original, themed) -> if (original === superCtx) return themed }

        // Same colours as the Compose theme (see toViewColors), when the device allows overriding them
        val viewColors = arguments?.getIntArray(VIEW_COLORS)
        val base = if (viewColors != null && applyViewColors(superCtx, viewColors)) {
            ContextThemeWrapper(superCtx, VIEW_COLORS_THEME_OVERLAY)
        } else {
            superCtx
        }
        val tv = TypedValue()
        base.theme.resolveAttribute(R.attr.preferenceTheme, tv, true)
        return ContextThemeWrapper(base, tv.resourceId).also { themedContext = superCtx to it }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        parentFragmentManager.themePreferenceDialogs(this)
        // The list scrolls under the title bar, so pad it instead of cutting it off
        val args = requireArguments()
        listView.clipToPadding = false
        // Mango: preference rows as grouped cards (category titles stay plain)
        listView.addCardRows(extraSidePaddingDp = 8, extraTopDp = -4, extraBottomDp = -4, gapDp = 3) { position ->
            val adapter = listView.adapter as? androidx.preference.PreferenceGroupAdapter
            val pref = adapter?.getItem(position)
            pref != null && pref !is androidx.preference.PreferenceCategory
        }
        // Mango: report how far the list scrolled, so the top gradient only shows once content is under the bar
        scrolledPx = 0f
        listView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                scrolledPx = recyclerView.computeVerticalScrollOffset().toFloat()
            }
        })
        listView.setPadding(
            listView.paddingLeft,
            args.getInt(PADDING_TOP),
            listView.paddingRight,
            args.getInt(PADDING_BOTTOM),
        )
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceScreen = populateScreen()
    }

    private fun populateScreen(): PreferenceScreen {
        val sourceId = requireArguments().getLong(SOURCE_ID)
        // SY -->
        val source = Injekt.get<SourceManager>()
            .getOrStub(sourceId)
            .let { source ->
                if (source is EnhancedHttpSource) {
                    if (source.enhancedSource is ConfigurableSource) {
                        source.source()
                    } else {
                        source.originalSource
                    }
                } else {
                    source
                }
            }
        // SY <--
        val sourceScreen = preferenceManager.createPreferenceScreen(requireContext())

        if (source is ConfigurableSource) {
            val dataStore = SharedPreferencesDataStore(source.sourcePreferences())
            preferenceManager.preferenceDataStore = dataStore

            // KMK -->
            try {
                // KMK <--
                source.setupPreferenceScreen(sourceScreen)
                // KMK -->
            } catch (e: Throwable) {
                // An extension that fails to build its settings (an Error such as TODO(), a class missing from the app)
                // would crash the app. Show its error instead, without the settings it added before failing.
                xLogE("Failed to set up the settings of ${source.name} (${source.lang}, ${source.id})", e)
                requireContext().toast(with(requireContext()) { e.formattedMessage })
                sourceScreen.removeAll()
            }
            // KMK <--
            sourceScreen.forEach { pref ->
                pref.isIconSpaceReserved = false
                pref.isSingleLineTitle = false
                if (pref is DialogPreference && pref.dialogTitle.isNullOrEmpty()) {
                    pref.dialogTitle = pref.title
                }

                // Apply incognito IME for EditTextPreference
                if (pref is EditTextPreference) {
                    val setListener = pref.getOnBindEditTextListener()
                    pref.setOnBindEditTextListener {
                        setListener?.onBindEditText(it)
                        it.setIncognito(lifecycleScope)
                    }
                }
            }
        }

        return sourceScreen
    }

    companion object {
        // Mango: vertical scroll offset of the preference list, read by the screen for the top gradient
        var scrolledPx by mutableFloatStateOf(0f)

        private const val SOURCE_ID = "source_id"
        private const val VIEW_COLORS = "view_colors"
        private const val PADDING_TOP = "padding_top"
        private const val PADDING_BOTTOM = "padding_bottom"

        fun getInstance(sourceId: Long, viewColors: IntArray, paddingTop: Int, paddingBottom: Int): SourcePreferencesFragment {
            return SourcePreferencesFragment().apply {
                arguments = Bundle().apply {
                    putLong(SOURCE_ID, sourceId)
                    putIntArray(VIEW_COLORS, viewColors)
                    putInt(PADDING_TOP, paddingTop)
                    putInt(PADDING_BOTTOM, paddingBottom)
                }
            }
        }
    }
}
