package com.worldvisionsoft.anotherplayer.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import kotlin.math.absoluteValue

private val LiveRed = Color(0xFFE5484D)

/**
 * Cover art for a catalogue item.
 *
 * Where there is no artwork — a live channel has no poster, and hotlinking a broadcaster's
 * logo is a trademark question this project does not need — a typographic tile stands in.
 * It is a designed card rather than a placeholder: a coloured ground, the name set large,
 * and a line saying what the thing is. A viewer should be able to tell a news channel from
 * a film without waiting for an image that is never coming.
 *
 * The same tile covers the loading and failure paths for items that do have artwork, since
 * both are ordinary states on a real network.
 */
@Composable
fun MediaArtwork(
    mediaId: String,
    title: String,
    artworkUri: String?,
    modifier: Modifier = Modifier,
    /** A short line under the title on the tile — what the item is, not a synopsis. */
    caption: String? = null,
    /** Adds a broadcast badge, so a channel reads as on-air at a glance. */
    isLive: Boolean = false,
    /** Off where the caller already draws the title over the artwork. */
    labelFallback: Boolean = true,
) {
    val tile: @Composable () -> Unit = {
        GeneratedTile(
            mediaId = mediaId,
            title = title,
            caption = caption,
            isLive = isLive,
            labelled = labelFallback,
        )
    }

    Box(
        // The title is announced by the enclosing card, so repeating it here would make a
        // screen reader say it twice.
        modifier = modifier.clearAndSetSemantics { },
    ) {
        if (artworkUri == null) {
            tile()
            return@Box
        }

        // Loading and failure both fall back to the tile, so a slow or dead image is never
        // an empty rectangle. Crossfade is configured once on the shared loader.
        SubcomposeAsyncImage(
            model = artworkUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = { tile() },
            error = { tile() },
        )
    }
}

@Composable
private fun GeneratedTile(
    mediaId: String,
    title: String,
    caption: String?,
    isLive: Boolean,
    labelled: Boolean,
) {
    val colors = remember(mediaId) { gradientFor(mediaId) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors)),
    ) {
        if (!labelled) return@Box

        if (isLive) {
            LiveBadge(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            caption?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(LiveRed)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
        )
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
