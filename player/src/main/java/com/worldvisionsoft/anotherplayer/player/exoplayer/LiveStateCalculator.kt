package com.worldvisionsoft.anotherplayer.player.exoplayer

import com.worldvisionsoft.anotherplayer.player.model.LiveState
import kotlin.math.abs

/**
 * Derives [LiveState] from the values a live stream reports.
 *
 * Kept as a pure function of plain numbers rather than reading a player, so the awkward
 * cases — a broadcast that has ended, an offset oscillating around the target, a window
 * that has not been reported yet — are covered by a table of inputs instead of by trying to
 * provoke them against a real stream.
 */
internal object LiveStateCalculator {
    /**
     * How far from the target offset still counts as being at the live edge.
     *
     * ExoPlayer continuously adjusts playback speed near the live edge to converge on the
     * target, so the measured offset never settles: it oscillates around it. Comparing for
     * equality, or testing whether the offset is merely below the target, makes the result
     * flip several times a second. The visible symptom is a live badge that flickers and a
     * jump-to-live control that appears while the viewer is already watching live.
     *
     * Two seconds comfortably exceeds the speed control's working range while staying well
     * under the point at which a viewer would consider themselves behind.
     */
    const val LIVE_EDGE_TOLERANCE_MS: Long = 2_000L

    /** Used when a stream declares no target of its own. Matches Media3's own default. */
    const val DEFAULT_TARGET_OFFSET_MS: Long = 5_000L

    /**
     * @param isLive whether the current item is live content, including a finished broadcast.
     * @param isDynamic whether the window is still growing, meaning the broadcast is ongoing.
     * @param liveOffsetMs offset from the live edge, or null when the player cannot report it.
     * @param targetOffsetMs offset the stream is trying to hold, or null when it declares none.
     * @param windowDurationMs length of the seekable window, or null when not yet known.
     * @param isSeekable whether the player will accept a seek on this item.
     */
    fun calculate(
        isLive: Boolean,
        isDynamic: Boolean,
        liveOffsetMs: Long?,
        targetOffsetMs: Long?,
        windowDurationMs: Long?,
        isSeekable: Boolean,
    ): LiveState? {
        if (!isLive) return null

        val target = targetOffsetMs?.takeIf { it > 0 } ?: DEFAULT_TARGET_OFFSET_MS
        val offset = liveOffsetMs ?: 0L

        return LiveState(
            // Only meaningful while the broadcast is ongoing. Once it ends the offset stops
            // being maintained, and reporting "at the live edge" for a finished stream would
            // keep a live badge on screen for something that is no longer live.
            isAtLiveEdge = isDynamic && isWithinLiveEdge(offset, target),
            liveOffsetMs = offset,
            targetOffsetMs = target,
            windowDurationMs = windowDurationMs?.takeIf { it > 0 } ?: 0L,
            isBroadcasting = isDynamic,
            canSeekToLiveEdge = isDynamic && isSeekable,
        )
    }

    /**
     * Being *ahead* of the target — closer to live than intended — is still at the live
     * edge, so the comparison is on absolute distance rather than on the signed difference.
     */
    private fun isWithinLiveEdge(offsetMs: Long, targetMs: Long): Boolean =
        abs(offsetMs - targetMs) <= LIVE_EDGE_TOLERANCE_MS || offsetMs <= targetMs
}
