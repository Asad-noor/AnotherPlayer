package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition

private val RestingTrack = 3.dp
private val ScrubbingTrack = 5.dp
private val RestingThumb = 5.dp
private val ScrubbingThumb = 8.dp

/** The bar is slim, but the area that accepts a finger is not. */
private val TouchTargetHeight = 32.dp

/**
 * The playback scrubber.
 *
 * Drawn rather than assembled from Material's `Slider`, which is built for settings screens:
 * its track and handle are deliberately substantial, and over video that reads as heavy
 * furniture sitting on top of the picture. A player scrubber wants to be a hairline that
 * grows under the finger.
 *
 * Drawing it also makes room for buffered progress, which the player already reports and a
 * `Slider` has nowhere to put. Knowing how much is loaded ahead is most of what a viewer
 * wants from this control when a stream is struggling.
 */
@Composable
internal fun PlaybackSeekBar(
    position: PlaybackPosition,
    isSeekable: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Local while a finger is down: the thumb must follow the finger rather than the
    // playback position, or the two fight and the thumb jumps back on every update.
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val isScrubbing = scrubFraction != null
    val canSeek = isSeekable && position.durationMs > 0

    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) ScrubbingTrack else RestingTrack,
        label = "trackHeight",
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isScrubbing) ScrubbingThumb else RestingThumb,
        label = "thumbRadius",
    )

    val progress = (scrubFraction ?: position.fraction ?: 0f).coerceIn(0f, 1f)
    val buffered = (position.bufferedFraction ?: 0f).coerceIn(progress, 1f)

    val activeColor = MaterialTheme.colorScheme.primary
    val bufferedColor = Color.White.copy(alpha = 0.38f)
    val inactiveColor = Color.White.copy(alpha = 0.18f)

    fun commit(fraction: Float) {
        if (position.durationMs > 0) onSeekTo((fraction * position.durationMs).toLong())
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TouchTargetHeight)
            // Drag and tap are separate detectors so that a tap anywhere on the bar seeks,
            // which is what a viewer expects from a progress bar, without a tap having to
            // register as a zero-distance drag first.
            .pointerInput(canSeek, position.durationMs) {
                if (!canSeek) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        scrubFraction = (offset.x / size.width).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        scrubFraction?.let(::commit)
                        scrubFraction = null
                    },
                    onDragCancel = { scrubFraction = null },
                ) { change, _ ->
                    scrubFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }.pointerInput(canSeek, position.durationMs) {
                if (!canSeek) return@pointerInput
                detectTapGestures { offset -> commit((offset.x / size.width).coerceIn(0f, 1f)) }
            }.semantics {
                contentDescription = "Playback position"
                stateDescription = describePlaybackTime(position.positionMs) +
                    " of " + describePlaybackTime(position.durationMs)
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                if (!canSeek) {
                    disabled()
                } else {
                    // Without this a screen reader can read the position but never change
                    // it, which makes the whole control decorative for anyone using one.
                    setProgress { target ->
                        commit(target.coerceIn(0f, 1f))
                        true
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centreY = size.height / 2f
            val stroke = trackHeight.toPx()
            // Inset by the cap radius so the rounded ends sit inside the bounds rather than
            // being clipped flat against them.
            val startX = stroke / 2f
            val endX = size.width - stroke / 2f
            val span = endX - startX

            fun line(fraction: Float, color: Color) {
                if (fraction <= 0f) return
                drawLine(
                    color = color,
                    start = Offset(startX, centreY),
                    end = Offset(startX + span * fraction, centreY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }

            line(1f, inactiveColor)
            line(buffered, bufferedColor)
            line(progress, activeColor)

            if (canSeek) {
                drawCircle(
                    color = activeColor,
                    radius = thumbRadius.toPx(),
                    center = Offset(startX + span * progress, centreY),
                )
            }
        }
    }
}
