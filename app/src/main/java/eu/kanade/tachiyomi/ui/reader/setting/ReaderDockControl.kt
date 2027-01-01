package eu.kanade.tachiyomi.ui.reader.setting

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR

// Mango: the items of the DropSauce style reader dock
enum class ReaderDockControl(val value: String, val titleRes: StringResource) {
    PreviousChapter("prev", MR.strings.action_previous_chapter),
    Slider("slider", KMR.strings.reader_dock_slider),
    NextChapter("next", MR.strings.action_next_chapter),
    Chapters("vc", MR.strings.chapters),
    WebView("wb", MR.strings.action_open_in_web_view),
    Browser("br", MR.strings.action_open_in_browser),
    Share("sh", MR.strings.action_share),
    ReadingMode("rm", MR.strings.viewer),
    Rotation("rot", MR.strings.rotation_type),
    CropBorders("crop", MR.strings.pref_crop_borders),
    PageLayout("pl", SYMR.strings.page_layout),

    /** Always on, so the reader settings stay reachable. */
    Settings("st", MR.strings.action_settings),
    ;

    data class Entry(val control: ReaderDockControl, val enabled: Boolean)

    companion object {
        const val DEFAULT = "prev,slider,next,vc,st"

        /** Every control in the user's order. A leading "-" marks a control that is switched off. */
        fun parse(value: String): List<Entry> {
            val saved = value.split(',').mapNotNull { token ->
                val control = entries.find { it.value == token.removePrefix("-") } ?: return@mapNotNull null
                Entry(control, control == Settings || !token.startsWith("-"))
            }.distinctBy { it.control }
            val missing = entries
                .filter { control -> saved.none { it.control == control } }
                .map { Entry(it, it == Settings) }
            return saved + missing
        }

        fun serialize(entries: List<Entry>): String {
            return entries.joinToString(",") { if (it.enabled) it.control.value else "-${it.control.value}" }
        }
    }
}
