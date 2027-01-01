package eu.kanade.presentation.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.InLibraryBadge
import eu.kanade.presentation.library.components.CommonMangaItemDefaults
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.asMangaCover
import tachiyomi.presentation.core.components.BadgeGroup

// Mango -->
// Same width as a cover of the plain row; tall enough to reach where the second title line ended below it
private val CoverWidth = 88.dp
private val CoverHeight = 172.dp

// As on DropSauce
private val CoverCorner = 20.dp
private val TitleScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color(0x73000000),
    1f to Color(0xCC000000),
)

// Same distance from the screen edges as the description and chapter cards
private val EdgeGap = 16.dp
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
    val isLooping = mangas.size >= 6
    // One more slot for the marker
    val cycleSize = if (isLooping) mangas.size + 1 else mangas.size
    val total = if (isLooping) cycleSize * LOOP_CYCLES else cycleSize

    key(total) {
        val state = rememberCarouselState(initialItem = if (isLooping) cycleSize * (LOOP_CYCLES / 2) else 0) { total }
        // Where the carousel is, to know which part of an item is inside it
        val carousel = remember { arrayOf<LayoutCoordinates?>(null) }

        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = CoverWidth,
            itemSpacing = 8.dp,
            flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(state = state),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EdgeGap, vertical = 12.dp)
                .height(CoverHeight)
                .onGloballyPositioned { carousel[0] = it },
        ) { index ->
            // Left edge of the item inside the carousel
            val left = remember { mutableFloatStateOf(Float.NaN) }
            val shape = rememberCarouselCoverShape(left, carousel)
            val entry = mangas.getOrNull(index % cycleSize)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        // Relative to the carousel itself: the direct parent is the item, where x is always 0
                        val parent = carousel[0]
                        if (parent != null && parent.isAttached && it.isAttached) {
                            left.floatValue = parent.localPositionOf(it, Offset.Zero).x
                        }
                    }
                    .clip(shape),
                contentAlignment = Alignment.Center,
            ) {
                if (entry == null) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Sync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val manga by getManga(entry)
                    RelatedCover(
                        manga = manga,
                        onClick = { onMangaClick(manga) },
                        onLongClick = { onMangaLongClick(manga) },
                        // The title stays at the visible left edge and fades away as its cover narrows
                        // (read while drawing only)
                        titleModifier = Modifier.graphicsLayer {
                            val info = carouselItemDrawInfo
                            alpha = if (info.maxSize > 0f) {
                                ((info.maskRect.width / info.maxSize - 0.74f) / 0.16f).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            translationX = info.maskRect.left
                        },
                    )
                }
            }
        }
    }
}

/** A cover of the plain row, shown while loading or for a few titles: the same look as in the carousel. */
@Composable
fun RelatedMangaTile(
    manga: Manga,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(CoverWidth)
            .height(CoverHeight)
            .clip(RoundedCornerShape(CoverCorner)),
    ) {
        RelatedCover(manga = manga, onClick = onClick, onLongClick = onLongClick)
    }
}

/** Cover with the title on its lower part, filling the parent. */
@Composable
private fun RelatedCover(
    manga: Manga,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    titleModifier: Modifier = Modifier,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        MangaCover.Book(
            data = manga.asMangaCover(),
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            alpha = if (manga.favorite) CommonMangaItemDefaults.BrowseFavoriteCoverAlpha else 1f,
            stretch = true,
        )
        BadgeGroup(modifier = Modifier.padding(8.dp).align(Alignment.TopStart)) {
            InLibraryBadge(enabled = manga.favorite)
        }
        Text(
            text = manga.title,
            style = MaterialTheme.typography.labelMedium.copy(
                shadow = Shadow(color = Color(0x66000000), blurRadius = 4f),
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .then(titleModifier)
                .background(TitleScrim)
                .padding(start = 10.dp, top = 28.dp, end = 8.dp, bottom = 10.dp),
        )
    }
}

/** The visible part of a carousel item, with rounded corners also while it leaves the carousel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarouselItemScope.rememberCarouselCoverShape(
    left: FloatState,
    carousel: Array<LayoutCoordinates?>,
): Shape {
    val density = LocalDensity.current
    val info = carouselItemDrawInfo
    return remember(info, density) {
        GenericShape { size, direction ->
            val mask = info.maskRect.intersect(Rect(Offset.Zero, size))
            val x = left.floatValue
            val width = carousel[0]?.takeIf { it.isAttached }?.size?.width ?: 0
            val rect = if (!x.isNaN() && width > 0) {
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
