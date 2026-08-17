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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue

/**
 * Stands in for cover art.
 *
 * The catalogue is assembled from public test streams, which come with video but not with
 * poster images. Rather than ship artwork of uncertain provenance, each title gets a
 * gradient derived from its identifier: stable across launches, distinct between titles, and
 * legible enough that a row of them reads as a catalogue rather than as missing images.
 *
 * When real artwork is available this becomes the placeholder an image loader shows first.
 */
@Composable
fun MediaArtwork(
    mediaId: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = remember(mediaId) { gradientFor(mediaId) }

    Box(
        modifier = modifier.background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.BottomStart,
    ) {
        // The title is already announced by the enclosing card, so repeating it here would
        // make a screen reader say it twice.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    ),
                ).clearAndSetSemantics { },
            contentAlignment = Alignment.BottomStart,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/**
 * Derives two colours from the identifier's hash. Saturation and lightness are fixed so that
 * every generated pair sits in the same visual register and white text stays readable over
 * it, whatever the hue turns out to be.
 */
private fun gradientFor(mediaId: String): List<Color> {
    val hue = (mediaId.hashCode().absoluteValue % 360).toFloat()
    return listOf(
        Color.hsl(hue, saturation = 0.45f, lightness = 0.32f),
        Color.hsl((hue + 40f) % 360f, saturation = 0.5f, lightness = 0.16f),
    )
}
