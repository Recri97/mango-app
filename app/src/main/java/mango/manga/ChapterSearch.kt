package mango.manga

import eu.kanade.tachiyomi.ui.manga.ChapterList

/** Chapters whose name, number or scanlator contains [query]. Only the list on screen is filtered. */
fun List<ChapterList.Item>.matchingSearch(query: String): List<ChapterList.Item> {
    val text = query.trim()
    if (text.isEmpty()) return this
    return filter { item ->
        item.chapter.name.contains(text, ignoreCase = true) ||
            item.chapter.number?.toString()?.contains(text, ignoreCase = true) == true ||
            item.chapter.scanlator?.contains(text, ignoreCase = true) == true
    }
}
