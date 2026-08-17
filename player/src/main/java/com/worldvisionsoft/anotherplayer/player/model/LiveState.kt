package com.worldvisionsoft.anotherplayer.player.model

/**
 * Live playback, present only while the current item actually is a live stream.
 *
 * [PlayerState.live] is null for video on demand rather than this type carrying an `isLive`
 * flag with meaningless offsets alongside it. The absence is the signal, so there is no
 * sentinel value for a consumer to misread.
 */
data class LiveState(
    /**
     * Whether the viewer is close enough to the live edge to be considered watching live.
     *
     * This is a tolerance band around [targetOffsetMs], not an exact comparison. ExoPlayer
     * continuously adjusts playback speed to converge on the target, so the measured offset
     * oscillates around it. An exact comparison makes this flip several times a second,
     * which shows up as a live badge that flickers and a jump-to-live control that appears
     * and disappears while the viewer is already watching live.
     */
    val isAtLiveEdge: Boolean,
    /** How far behind the live edge playback currently is. */
    val liveOffsetMs: Long,
    /** The offset the stream is trying to hold, from the stream or from an override. */
    val targetOffsetMs: Long,
    /** Length of the currently seekable window, which slides as the broadcast continues. */
    val windowDurationMs: Long,
    /**
     * Whether the broadcast is still producing media. A finished live stream stays "live"
     * while its recording remains seekable, so this is what a live indicator should follow.
     */
    val isBroadcasting: Boolean,
    /** Whether jumping to the live edge is currently possible. */
    val canSeekToLiveEdge: Boolean,
) {
    /** True when the viewer is behind live far enough that offering a jump is useful. */
    val isBehindLiveEdge: Boolean
        get() = isBroadcasting && !isAtLiveEdge
}
