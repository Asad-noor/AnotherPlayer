package com.worldvisionsoft.anotherplayer.feature.catalog

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.worldvisionsoft.anotherplayer.core.designsystem.component.MediaArtwork
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCollection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.absoluteValue

private val CARD_WIDTH = 140.dp

/** Cover art is printed portrait, so the cards are too. */
private const val POSTER_ASPECT_RATIO = 2f / 3f

/** Long enough to read a title and decide, short enough that the row feels alive. */
private const val HERO_DWELL_MS = 5_000L

@Composable
internal fun CatalogScreen(
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CatalogContent(
        uiState = uiState,
        onMediaSelected = onMediaSelected,
        modifier = modifier,
    )
}

@Composable
private fun CatalogContent(
    uiState: CatalogUiState,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (uiState) {
            CatalogUiState.Loading -> CircularProgressIndicator()

            CatalogUiState.Failed -> Text(
                text = "The catalogue could not be loaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            is CatalogUiState.Ready -> CatalogList(
                featured = uiState.featured,
                collections = uiState.collections,
                onMediaSelected = onMediaSelected,
            )
        }
    }
}

@Composable
private fun CatalogList(
    featured: List<Media>,
    collections: List<MediaCollection>,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Insets as content padding rather than a margin, so rows scroll under the system bars
    // instead of stopping short of them.
    val insets = WindowInsets.safeDrawing.asPaddingValues()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = insets.calculateTopPadding(),
            bottom = insets.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        if (featured.isNotEmpty()) {
            item(key = "featured") {
                FeaturedCarousel(featured = featured, onMediaSelected = onMediaSelected)
            }
        }

        items(items = collections, key = { it.id }) { collection ->
            CollectionRow(collection = collection, onMediaSelected = onMediaSelected)
        }
    }
}

/**
 * The promoted items at the top of the catalogue.
 *
 * A pager rather than a row, because these are meant to be dwelt on one at a time. Side
 * padding leaves the neighbouring cards peeking, which is what tells the viewer there is
 * more to swipe to without needing a scrollbar or an arrow.
 */
@Composable
private fun FeaturedCarousel(
    featured: List<Media>,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { featured.size })

    AutoAdvance(pagerState = pagerState, pageCount = featured.size)

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 44.dp),
        pageSpacing = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(430.dp),
    ) { page ->
        val media = featured[page]

        // Distance of this page from the settled position, 0 at rest and approaching 1 as it
        // leaves. Read inside graphicsLayer so scrolling only re-runs the draw phase — the
        // composition and layout of every page do not repeat on each frame of the swipe.
        FeaturedCard(
            media = media,
            onClick = { onMediaSelected(media.id) },
            modifier = Modifier.graphicsLayer {
                val distance = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                ).absoluteValue.coerceIn(0f, 1f)

                // Off-centre cards sit back and fade slightly, so the settled one is
                // unambiguous even mid-swipe.
                val scale = 1f - (distance * 0.12f)
                scaleX = scale
                scaleY = scale
                alpha = 1f - (distance * 0.35f)
            },
        )
    }
}

@Composable
private fun FeaturedCard(
    media: Media,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "Featured: ${media.title}. ${media.synopsis}"
            },
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box {
            MediaArtwork(
                mediaId = media.id,
                title = media.title,
                artworkUri = media.artworkUri,
                isLive = media.isLive,
                // The overlay below already names it.
                labelFallback = false,
                modifier = Modifier.fillMaxSize(),
            )

            // A scrim only where the text sits: darkening the whole poster to make a caption
            // readable throws away the artwork the caption is describing.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        // Deep enough to stay readable over poster art, which often carries
                        // its own printed title and credits exactly where a caption sits.
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.75f),
                                Color.Black.copy(alpha = 0.95f),
                            ),
                        ),
                    ).padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = media.tagline(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CollectionRow(
    collection: MediaCollection,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = collection.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Each row keeps its own scroll position, so returning from the player leaves the
        // catalogue where the viewer left it.
        val listState = rememberLazyListState()

        LazyRow(
            state = listState,
            // Snapping is what separates a catalogue row from a plain scrolling strip: a
            // fling settles on a card rather than halfway across two.
            flingBehavior = rememberSnapFlingBehavior(listState),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = collection.media, key = { it.id }) { media ->
                MediaCard(media = media, onClick = { onMediaSelected(media.id) })
            }
        }
    }
}

@Composable
private fun MediaCard(
    media: Media,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(CARD_WIDTH)
            .clickable(onClick = onClick)
            // One description for the whole card: a screen reader should announce a title
            // once, not walk the artwork and the label separately.
            .semantics(mergeDescendants = true) {
                contentDescription = "${media.title}. ${media.synopsis}"
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaArtwork(
            mediaId = media.id,
            title = media.title,
            artworkUri = media.artworkUri,
            caption = media.genres.joinToString(" · "),
            isLive = media.isLive,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(POSTER_ASPECT_RATIO)
                .clip(RoundedCornerShape(10.dp)),
        )

        // A typographic tile already carries the title and what the thing is, so a card
        // using one needs nothing beneath it. Poster art carries neither reliably, so those
        // cards get both.
        if (media.artworkUri != null) {
            Text(
                text = media.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = media.tagline(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Advances the hero carousel on its own.
 *
 * Three things stop it, and each one matters more than the effect itself:
 *
 * - Touching it. `collectLatest` cancels the pending wait whenever a scroll starts or the
 *   page settles, so the timer restarts from the card the viewer landed on. Without that,
 *   the carousel yanks itself away mid-read, which is the usual reason these are disliked.
 * - Leaving the screen. Tied to the resumed state, so a backgrounded app is not animating
 *   a pager nobody is looking at.
 * - Turning animations off. A carousel that moves by itself is motion the viewer did not
 *   ask for and cannot pause, so the system-wide animation setting is treated as consent
 *   being withdrawn.
 */
@Composable
private fun AutoAdvance(pagerState: PagerState, pageCount: Int) {
    val animationsEnabled = rememberAnimationsEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current

    if (pageCount <= 1 || !animationsEnabled) return

    LaunchedEffect(pagerState, pageCount, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Keyed on the settled page, not on scroll progress. Watching scroll progress
            // looks right and is self-defeating: animateScrollToPage sets it, which emits a
            // new value, which makes collectLatest cancel the scroll it just started.
            snapshotFlow { pagerState.settledPage }
                .collectLatest { page ->
                    delay(HERO_DWELL_MS)
                    // Never move the pager out from under a finger that is on the screen.
                    if (!pagerState.isScrollInProgress) {
                        pagerState.animateScrollToPage((page + 1) % pageCount)
                    }
                }
        }
    }
}

/**
 * Whether the device has animations switched on.
 *
 * Read once: this is a developer and accessibility setting, not something that changes while
 * a screen is open, so observing it would cost more than it is worth.
 */
@Composable
private fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

/** A single line of context under a title: what it is, or when it is from. */
private fun Media.tagline(): String = when {
    isLive -> "LIVE"
    else -> listOfNotNull(year?.toString(), genres.firstOrNull()).joinToString(" · ")
}
