package com.worldvisionsoft.anotherplayer.player.model

/**
 * Where playback is in its lifecycle.
 *
 * [Buffering] carries whether anything has been shown yet, because the two cases need
 * different presentation: before the first frame there is nothing to show but a loading
 * indicator, while a stall during playback should leave the last frame visible. Replacing a
 * frozen frame with a blank loading screen on every brief stall is more disruptive than the
 * stall itself.
 */
sealed interface PlaybackState {
    data object Idle : PlaybackState

    data class Buffering(
        val isInitial: Boolean,
    ) : PlaybackState

    data object Ready : PlaybackState

    data object Ended : PlaybackState
}
