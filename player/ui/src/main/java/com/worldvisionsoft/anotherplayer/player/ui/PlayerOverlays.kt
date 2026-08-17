package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import com.worldvisionsoft.anotherplayer.player.model.RecoveryReason
import com.worldvisionsoft.anotherplayer.player.model.RecoveryState

/**
 * Shown while the first frame is still being prepared.
 *
 * Covers the surface, because there is nothing behind it yet.
 */
@Composable
internal fun LoadingOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .semantics {
                contentDescription = "Loading video"
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Shown when playback stalls after it has already started.
 *
 * Deliberately does not cover the surface. The last frame stays visible, because replacing
 * it with a blank loading screen on every brief stall is more disruptive than the stall.
 */
@Composable
internal fun RebufferingIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "Buffering"
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(40.dp),
            color = Color.White,
        )
    }
}

/**
 * Shown when playback has failed.
 *
 * The viewer is told what happened in ordinary language and offered the one action that
 * might help. Error codes and stack traces stay in the logs; they mean nothing to the person
 * watching and make a product look broken rather than informative.
 */
@Composable
internal fun PlayerErrorOverlay(
    error: PlayerError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            // Clears the system bars, and with them the back control that sits over the
            // top-left of the video.
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = error.headline(),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = error.explanation(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            if (error.isRetryable) {
                Button(onClick = onRetry) {
                    Text(text = "Try again")
                }
            }
        }
    }
}

/**
 * Covers the surface until the first frame is ready.
 *
 * A rendering surface shows whatever was last drawn into it, which on reuse can be a frame
 * from previous content. The shutter is what stops that flashing up.
 */
@Composable
internal fun Shutter(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            // Purely decorative: a screen reader announcing a black rectangle helps nobody.
            .clearAndSetSemantics { },
    )
}

private fun PlayerError.headline(): String = when (this) {
    is PlayerError.Network -> "No connection"
    is PlayerError.Timeout -> "Connection timed out"
    is PlayerError.StreamUnavailable -> "This video is unavailable"
    is PlayerError.UnsupportedMedia -> "This video cannot be played"
    is PlayerError.Decoder -> "This device cannot play this video"
    is PlayerError.Authentication -> "You do not have access to this video"
    is PlayerError.BehindLiveWindow -> "Rejoining the live stream"
    is PlayerError.Unknown -> "Playback stopped"
}

private fun PlayerError.explanation(): String = when (this) {
    is PlayerError.Network -> "Check your connection and try again."
    is PlayerError.Timeout -> "The stream took too long to respond."
    is PlayerError.StreamUnavailable -> "The stream could not be loaded right now."
    is PlayerError.UnsupportedMedia -> "Its format is not supported."
    is PlayerError.Decoder -> "The video uses a codec this device does not support."
    is PlayerError.Authentication -> "Playback was refused."
    is PlayerError.BehindLiveWindow -> "Playback fell too far behind the live edge."
    is PlayerError.Unknown -> "Something went wrong during playback."
}

/**
 * Shown while the player is repairing a failure by itself.
 *
 * Says what is happening rather than only that something is. A viewer who can see that the
 * stream is reconnecting will wait; a bare spinner is indistinguishable from a hang, and is
 * what makes people force-quit an application that was about to recover.
 */
@Composable
internal fun RecoveringIndicator(
    recovery: RecoveryState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = recovery.message()
                },
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = Color.White,
            )
            Text(
                text = recovery.message(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun RecoveryState.message(): String = when (reason) {
    RecoveryReason.BehindLiveWindow -> "Rejoining the live stream"
    RecoveryReason.Network -> "Reconnecting ($attempt of $maxAttempts)"
}
