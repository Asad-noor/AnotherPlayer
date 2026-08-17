package com.worldvisionsoft.anotherplayer.player

import androidx.media3.common.Player
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import kotlinx.coroutines.flow.StateFlow

/**
 * Playback, as the rest of the application sees it.
 *
 * The abstraction boundary is drawn around playback *behaviour*, not around Media3's
 * `Player` type. `Player` is already an interface with several implementations — `ExoPlayer`,
 * `MediaController`, `SimpleBasePlayer`, `CastPlayer` — so duplicating it method for method
 * would substitute nothing and would need widening every time a screen wanted a capability
 * Media3 already had.
 *
 * What this interface hides is everything that decides how playback behaves: player
 * construction and configuration, buffering policy, stream format resolution, listener
 * plumbing, error mapping and live handling.
 *
 * ### Threading
 *
 * Media3 requires that a player is only accessed from the thread it was built on. Instances
 * are built on the main thread, so every method here is main-thread only. This is a
 * precondition of the interface rather than something each caller has to rediscover.
 *
 * ### Lifetime
 *
 * A controller owns a player, which is expensive and holds a scarce hardware decoder.
 * Whoever creates one owns it and must call [release]. In this application that is the
 * player screen's view model, which releases in `onCleared`.
 */
interface PlaybackController {
    /** The current playback state. Never replays stale values: it is always the latest snapshot. */
    val state: StateFlow<PlayerState>

    /**
     * Playback progress, separate from [state] because it changes several times a second
     * and only the progress bar and timestamps consume it.
     *
     * Updates are produced only while this flow is collected, so a screen that hides its
     * controls stops the work simply by no longer collecting.
     */
    val position: StateFlow<PlaybackPosition>

    /**
     * Reads the current position once, without subscribing.
     *
     * [position] only produces values while it is collected, which is what keeps it cheap.
     * Saving playback position for process death is a one-shot read at a moment when nothing
     * is collecting, so it needs its own accessor rather than the last value of a flow that
     * may never have run.
     */
    fun currentPosition(): PlaybackPosition

    /**
     * The underlying Media3 player, exposed for one purpose: attaching a rendering surface,
     * which `media3-ui-compose` cannot do without a real `Player`.
     *
     * Do not issue commands through it. Doing so bypasses state derivation and the recovery
     * policy, so the state this controller publishes would no longer describe what the
     * player is actually doing.
     */
    val mediaPlayer: Player

    /**
     * Prepares [item] for playback. Does not start it; call [play] for that, or set
     * [playWhenReady] to start as soon as buffering allows.
     */
    fun setMedia(
        item: PlayerMediaItem,
        startPositionMs: Long = UNSET_START_POSITION,
        playWhenReady: Boolean = false,
    )

    fun play()

    fun pause()

    /** Stops playback and releases the loaded media, leaving the controller reusable. */
    fun stop()

    fun seekTo(positionMs: Long)

    fun seekForward()

    fun seekBack()

    /** Restarts the current item from the beginning. */
    fun replay()

    /**
     * Jumps to the live edge, using the stream's default position rather than the end of
     * the buffer. Seeking to the very edge leaves no safety margin and stalls immediately.
     * No effect when the current item is not live.
     */
    fun seekToLiveEdge()

    fun setPlaybackSpeed(speed: Float)

    /**
     * Chooses the video rendition, or hands the decision back to adaptive selection.
     *
     * Pinning a rendition is the viewer's choice to make and their bandwidth to bear, so it
     * is honoured until they change it rather than being overridden when conditions move.
     */
    fun selectVideoTrack(choice: TrackChoice)

    fun selectAudioTrack(choice: TrackChoice)

    /** [TrackChoice.Disabled] turns subtitles off, which is the usual default. */
    fun selectTextTrack(choice: TrackChoice)

    /** Re-prepares the current item after a failure. No effect when there is no error. */
    fun retry()

    /**
     * Releases the player and stops all state production. The controller must not be used
     * afterwards. Safe to call more than once.
     */
    fun release()

    companion object {
        /** Start from the item's default position: the beginning, or the live edge for a live stream. */
        const val UNSET_START_POSITION: Long = -1L
    }
}
