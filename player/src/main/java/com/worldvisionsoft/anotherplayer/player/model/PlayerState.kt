package com.worldvisionsoft.anotherplayer.player.model

/**
 * Everything the user interface needs to render playback, as one immutable value.
 *
 * Recomputed as a snapshot of the player rather than accumulated from events. Media3
 * already guarantees the player is internally consistent; maintaining a parallel
 * accumulator would mean maintaining a second state machine that can disagree with the
 * first, and disagreements of that kind only reproduce after a particular sequence of
 * events.
 *
 * Position is deliberately absent — see [PlaybackPosition].
 */
data class PlayerState(
    val playback: PlaybackState,
    val isPlaying: Boolean,
    val mediaItem: PlayerMediaItem?,
    val timeline: PlaybackTimeline,
    /** Present only while the current item is a live stream. */
    val live: LiveState?,
    val tracks: TrackSelectionState,
    /** Set only when the failure is being surfaced. Null while [recovery] is in progress. */
    val error: PlayerError?,
    /** Set while an automatic recovery is in flight, in which case [error] is null. */
    val recovery: RecoveryState?,
    val playbackSpeed: Float,
    val videoDimensions: VideoDimensions,
) {
    /** True before anything is playable: no media prepared, or preparing the first frame. */
    val isLoading: Boolean
        get() = playback is PlaybackState.Buffering && playback.isInitial

    /** True when playback has started but has stalled. The last frame should stay visible. */
    val isRebuffering: Boolean
        get() = playback is PlaybackState.Buffering && !playback.isInitial

    /** True while the player is repairing a failure without the viewer needing to act. */
    val isRecovering: Boolean
        get() = recovery != null

    companion object {
        val Empty = PlayerState(
            playback = PlaybackState.Idle,
            isPlaying = false,
            mediaItem = null,
            timeline = PlaybackTimeline.Unknown,
            live = null,
            tracks = TrackSelectionState.Empty,
            error = null,
            recovery = null,
            playbackSpeed = 1f,
            videoDimensions = VideoDimensions.Unknown,
        )
    }
}

/** The shape of the current item: how long it is and what can be done with it. */
data class PlaybackTimeline(
    val durationMs: Long,
    val isSeekable: Boolean,
    /** Whether the current item is live content, including a finished broadcast. */
    val isLive: Boolean,
) {
    val hasKnownDuration: Boolean
        get() = durationMs > 0

    companion object {
        val Unknown = PlaybackTimeline(
            durationMs = UNKNOWN_TIME_MS,
            isSeekable = false,
            isLive = false,
        )
    }
}

/**
 * Video dimensions, used to size the rendering surface before the first frame arrives.
 */
data class VideoDimensions(
    val width: Int,
    val height: Int,
    val pixelAspectRatio: Float,
) {
    /** Display aspect ratio, or `null` while the size is still unknown. */
    val aspectRatio: Float?
        get() = if (width > 0 && height > 0) width * pixelAspectRatio / height else null

    companion object {
        val Unknown = VideoDimensions(width = 0, height = 0, pixelAspectRatio = 1f)
    }
}
