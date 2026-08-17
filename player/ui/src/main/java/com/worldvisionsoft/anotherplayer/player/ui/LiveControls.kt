package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.worldvisionsoft.anotherplayer.player.model.LiveState

private val LiveRed = Color(0xFFE5484D)

/**
 * The live indicator, which doubles as the control for returning to the live edge.
 *
 * One element rather than two: a separate badge and jump button would say the same thing
 * twice, and the badge is exactly where a viewer looks when they want to know whether they
 * are watching live.
 *
 * Tinted while at the live edge and muted while behind it, so the state is legible without
 * reading the label.
 */
@Composable
internal fun LiveBadge(
    live: LiveState,
    onGoLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAtEdge = live.isAtLiveEdge
    val canReturn = live.isBehindLiveEdge && live.canSeekToLiveEdge

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isAtEdge) LiveRed else Color.White.copy(alpha = 0.16f))
            .let { if (canReturn) it.clickable(onClick = onGoLive) else it }
            // 48dp is the minimum comfortable touch target, and this is often pressed while
            // the viewer is already annoyed at having fallen behind.
            .defaultMinSize(minHeight = 32.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = if (canReturn) "Go to live" else "Live"
                stateDescription = when {
                    !live.isBroadcasting -> "Broadcast ended"
                    isAtEdge -> "Watching live"
                    else -> "Behind live by ${describePlaybackTime(live.liveOffsetMs)}"
                }
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isAtEdge) Color.White else LiveRed.copy(alpha = 0.7f)),
        )
        Text(
            text = if (canReturn) "GO LIVE" else "LIVE",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
        )
    }
}

/**
 * How far behind the live edge playback is, shown only when that is actually true.
 *
 * Rendering "-0:00" while at the live edge would be noise, and worse, would flicker as the
 * offset oscillates around the target.
 */
@Composable
internal fun LiveOffsetLabel(live: LiveState, modifier: Modifier = Modifier) {
    if (!live.isBehindLiveEdge) return

    Text(
        text = "-${formatPlaybackTime(live.liveOffsetMs)}",
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.7f),
        modifier = modifier.semantics {
            contentDescription = "Behind live by ${describePlaybackTime(live.liveOffsetMs)}"
        },
    )
}
