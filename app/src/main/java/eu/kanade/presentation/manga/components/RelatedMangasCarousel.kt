package eu.kanade.presentation.manga.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.IntState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.browse.components.InLibraryBadge
import eu.kanade.presentation.library.components.CommonMangaItemDefaults
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.presentation.core.components.BadgeGroup

// Mango -->
// The size of a cover in the plain row, kept as it was
private val CoverWidth = 88.dp
private val CoverHeight = 132.dp
private val CoverCorner = 14.dp
private const val LOOP_CYCLES = 200

/**
 * Related titles as on DropSauce: a Material 3 multi-browse carousel, whose covers narrow towards the end and
 * snap into place. With enough titles it loops, with a marker between the last and the first one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatedMangasCarousel(
    mangas: List<Manga>,
    getManga: @Composable (Manga) -> State<Manga>,
    onMangaClick: (Manga) -> Unit,
    onMangaLongClick: (Manga) -> Unit,
) {
    val density = LocalDensity.current
    // Three lines of title under the cover
    val itemHeight = CoverHeight + with(density) { 18.sp.toDp() } * 3 + 8.dp
    val isLooping = mangas.size >= 6
    // One more slot for the marker
    val cycleSize = if (isLooping) mangas.size + 1 else mangas.size
    val total = if (isLooping) cycleSize * LOOP_CYCLES else cycleSize

    key(total) {
        val state = rememberCarouselState(initialItem = if (isLooping) cycleSize * (LOOP_CYCLES / 2) else 0) { total }
        val carouselWidth = remember { mutableIntStateOf(0) }

        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = CoverWidth,
            itemSpacing = 8.dp,
            flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(state = state),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .height(itemHeight)
                .onSizeChanged { carouselWidth.intValue = it.width },
        ) { index ->
            val left = remember { mutableFloatStateOf(0f) }
            val shape = rememberCarouselCoverShape(left, carouselWidth)
            val entry = mangas.getOrNull(index % cycleSize)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { left.floatValue = it.positionInParent().x },
            ) {
                if (entry == null) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(CoverHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val manga by getManga(entry)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CoverHeight)
                            .clip(shape)
                            .combinedClickable(
                                onClick = { onMangaClick(manga) },
                                onLongClick = { onMangaLongClick(manga) },
                            ),
                    ) {
                        MangaCover.Book(
                            data = manga.asMangaCover(),
                            modifier = Modifier.fillMaxSize(),
                            shape = RectangleShape,
                            alpha = if (manga.favorite) CommonMangaItemDefaults.BrowseFavoriteCoverAlpha else 1f,
                            stretch = true,
                        )
                        BadgeGroup(modifier = Modifier.padding(4.dp).align(Alignment.TopStart)) {
                            InLibraryBadge(enabled = manga.favorite)
                        }
                    }
                    Text(
                        text = manga.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            // The title fades away as its cover narrows (read while drawing only)
                            .graphicsLayer {
                                val info = carouselItemDrawInfo
                                alpha = if (info.maxSize > 0f) {
                                    ((info.maskRect.width / info.maxSize - 0.74f) / 0.16f).coerceIn(0f, 1f)
                                } else {
                                    1f
                                }
                                translationX = info.maskRect.left
                            }
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/** The visible part of a carousel item, with rounded corners also while it leaves the carousel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarouselItemScope.rememberCarouselCoverShape(
    left: FloatState,
    carouselWidth: IntState,
): Shape {
    val density = LocalDensity.current
    val info = carouselItemDrawInfo
    return remember(info, density) {
        GenericShape { size, direction ->
            val mask = info.maskRect.intersect(Rect(Offset.Zero, size))
            val x = left.floatValue
            val width = carouselWidth.intValue
            val rect = if (width > 0) {
                val start = mask.left.coerceAtLeast(-x)
                Rect(start, mask.top, mask.right.coerceAtMost(width - x).coerceAtLeast(start), mask.bottom)
            } else {
                mask
            }
            if (rect.width > 0.5f && rect.height > 0.5f) {
                val corners = RoundedCornerShape(CoverCorner)
                addOutline(corners.createOutline(rect.size, direction, density))
                translate(rect.topLeft)
            }
        }
    }
}
// Mango <--
