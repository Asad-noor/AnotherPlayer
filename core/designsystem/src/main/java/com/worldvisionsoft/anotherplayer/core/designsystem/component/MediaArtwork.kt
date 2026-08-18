package com.worldvisionsoft.anotherplayer.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import kotlin.math.absoluteValue

/**
 * Cover art for a catalogue item.
 *
 * Falls back to a generated tile whenever there is no artwork, while it loads, or if the
 * load fails. Every one of those is a normal state for a remote image on a real network, and
 * a row of grey rectangles is what makes a catalogue look broken; a deliberate coloured tile
 * with the title on it does not.
 *
 * The tile's hue is derived from the identifier, so it is stable across launches and
 * distinct between titles rather than random on each composition.
 */
@Composable
fun MediaArtwork(
    mediaId: String,
    title: String,
    artworkUri: String?,
    modifier: Modifier = Modifier,
    /**
     * Whether the fallback tile labels itself. Off where the caller already shows the title
     * over the artwork, since two titles stacked on one tile is worse than none.
     */
    labelFallback: Boolean = true,
) {
    Box(
        // The title is announced by the enclosing card, so repeating it here would make a
        // screen reader say it twice.
        modifier = modifier.clearAndSetSemantics { },
    ) {
        if (artworkUri == null) {
            GeneratedTile(mediaId = mediaId, title = title, labelled = labelFallback)
            return@Box
        }

        // The loading and error slots both fall back to the generated tile, so a slow or
        // failed image is never an empty rectangle. Crossfade is configured once on the
        // shared loader rather than per call site.
        SubcomposeAsyncImage(
            model = artworkUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = { GeneratedTile(mediaId = mediaId, title = title, labelled = labelFallback) },
            error = { GeneratedTile(mediaId = mediaId, title = title, labelled = labelFallback) },
        )
    }
}

@Composable
private fun GeneratedTile(mediaId: String, title: String, labelled: Boolean) {
    val colors = remember(mediaId) { gradientFor(mediaId) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.BottomStart,
    ) {
        if (labelled) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/**
 * Two colours derived from the identifier's hash. Saturation and lightness are fixed so that
 * every generated pair sits in the same visual register and white text stays readable over
 * it, whatever hue it lands on.
 */
private fun gradientFor(mediaId: String): List<Color> {
    val hue = (mediaId.hashCode().absoluteValue % 360).toFloat()
    return listOf(
        Color.hsl(hue, saturation = 0.45f, lightness = 0.32f),
        Color.hsl((hue + 40f) % 360f, saturation = 0.5f, lightness = 0.16f),
    )
}
