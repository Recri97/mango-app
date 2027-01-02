package mango.recents

import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import eu.kanade.tachiyomi.util.lang.toLocalDate
import tachiyomi.domain.updates.model.UpdatesWithRelations

val UpdatesWithRelations.groupKey: String
    get() = "${dateFetch.toLocalDate()}-$mangaId"

/** Puts the chapters of one manga next to each other within their day. */
fun List<UpdatesItem>.groupedByDayAndManga(): List<UpdatesItem> {
    return groupBy { it.update.groupKey }.values.flatten()
}
