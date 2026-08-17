package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.worldvisionsoft.anotherplayer.player.model.LiveState
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlaybackState
import com.worldvisionsoft.anotherplayer.player.model.PlayerState

/**
 * The transport controls drawn over the video.
 *
 * Stateless apart from the scrub gesture, which has to be local: while a finger is down the
 * thumb must follow it rather than the playback position, or the two fight each other and
 * the thumb jumps back on every position update.
 */
@Composable
internal fun PlayerControls(
    state: PlayerState,
    position: PlaybackPosition,
    isVisible: Boolean,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onReplay: () -> Unit,
    onGoLive: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFullscreen: () -> Unit,
    isFullscreen: Boolean,
    hasSettings: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // A scrim rather than a flat overlay: controls need contrast against
                // arbitrary video, and darkening the whole frame evenly hides more of it
                // than necessary.
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.75f),
                        ),
                    ),
                ),
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Hidden rather than disabled when the stream offers no alternatives: a
                // permanently dead control is worse than no control.
                if (hasSettings) {
                    ControlButton(
                        icon = Icons.Filled.Tune,
                        description = "Playback settings",
                        size = 48.dp,
                        onClick = onOpenSettings,
                    )
                }
                ControlButton(
                    icon = if (isFullscreen) {
                        Icons.Filled.FullscreenExit
                    } else {
                        Icons.Filled.Fullscreen
                    },
                    description = if (isFullscreen) "Exit fullscreen" else "Enter fullscreen",
                    size = 48.dp,
                    onClick = onToggleFullscreen,
                )
            }

            CentreControls(
                state = state,
                onPlayPause = onPlayPause,
                onSeekBack = onSeekBack,
                onSeekForward = onSeekForward,
                onReplay = onReplay,
                modifier = Modifier.align(Alignment.Center),
            )

            ProgressControls(
                position = position,
                isSeekable = state.timeline.isSeekable,
                live = state.live,
                onSeekTo = onSeekTo,
                onGoLive = onGoLive,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun CentreControls(
    state: PlayerState,
    onPlayPause: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasEnded = state.playback is PlaybackState.Ended

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlButton(
            icon = Icons.Filled.Replay10,
            description = "Seek back ten seconds",
            enabled = state.timeline.isSeekable,
            onClick = onSeekBack,
        )

        ControlButton(
            icon = when {
                hasEnded -> Icons.Filled.Replay
                state.isPlaying -> Icons.Filled.Pause
                else -> Icons.Filled.PlayArrow
            },
            description = when {
                hasEnded -> "Replay"
                state.isPlaying -> "Pause"
                else -> "Play"
            },
            // The state description is what a screen reader announces on change, so a
            // toggle reports what it did rather than only what it is labelled.
            stateDescription = if (state.isPlaying) "Playing" else "Paused",
            size = 72.dp,
            onClick = if (hasEnded) onReplay else onPlayPause,
        )

        ControlButton(
            icon = Icons.Filled.Forward10,
            description = "Seek forward ten seconds",
            enabled = state.timeline.isSeekable,
            onClick = onSeekForward,
        )
    }
}

@Composable
private fun ControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stateDescription: String? = null,
    size: Dp = 56.dp,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        // 48dp is the minimum comfortable touch target; these sit above it because they are
        // pressed while holding a phone one-handed and often while moving.
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = description
                stateDescription?.let { this.stateDescription = it }
            },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
private fun ProgressControls(
    position: PlaybackPosition,
    isSeekable: Boolean,
    live: LiveState?,
    onSeekTo: (Long) -> Unit,
    onGoLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val showHours = position.durationMs >= ONE_HOUR_MS

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = scrubFraction ?: position.fraction ?: 0f,
            onValueChange = { scrubFraction = it },
            onValueChangeFinished = {
                scrubFraction?.let { fraction ->
                    if (position.durationMs > 0) {
                        onSeekTo((fraction * position.durationMs).toLong())
                    }
                }
                scrubFraction = null
            },
            enabled = isSeekable && position.durationMs > 0,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
            ),
            modifier = Modifier.semantics {
                contentDescription = "Playback position"
                stateDescription = describePlaybackTime(position.positionMs) +
                    " of " + describePlaybackTime(position.durationMs)
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (live != null) {
                // A live stream has no total running time to count towards, so the position
                // and duration pair would be meaningless. What matters is whether the viewer
                // is at the edge and, if not, by how much.
                LiveBadge(live = live, onGoLive = onGoLive)
                LiveOffsetLabel(live = live)
            } else {
                Text(
                    text = formatPlaybackTime(position.positionMs, showHours),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
                Text(
                    text = formatPlaybackTime(position.durationMs, showHours),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
    }
}

private const val ONE_HOUR_MS = 3_600_000L
