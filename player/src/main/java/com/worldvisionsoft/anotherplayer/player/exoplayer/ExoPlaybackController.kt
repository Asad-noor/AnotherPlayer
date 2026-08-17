package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.annotation.MainThread
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.PlaybackLogger
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.RecoveryReason
import com.worldvisionsoft.anotherplayer.player.model.RecoveryState
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import com.worldvisionsoft.anotherplayer.player.model.UNKNOWN_TIME_MS
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The ExoPlayer-backed [PlaybackController].
 *
 * Note the constructor parameter: this class binds to Media3's `Player` interface, not to
 * `ExoPlayer`. Nothing it does requires the ExoPlayer type, and that is deliberate — a
 * `MediaController` backed by a session service is also a `Player`, so adopting background
 * playback would change what the factory constructs rather than anything in here, in the
 * state model, or in any screen. The ExoPlayer-specific decisions — buffering policy, seek
 * increments, renderer configuration — live in [PlaybackPlayerFactory].
 *
 * The class keeps its name because it is paired with that factory and is what the
 * application actually runs. See ADR 0005 for the evaluation and its limits.
 *
 * Must be constructed on the main thread. Media3 requires a player to be accessed only from
 * the thread it was built on, and this class adopts that thread for every operation.
 *
 * Media3 marks its ExoPlayer-level API as unstable and requires an explicit opt-in. It is
 * granted on this declaration rather than through a module-wide compiler flag, so that the
 * annotation records exactly which code is exposed to API that can change between Media3
 * releases and new code does not inherit the opt-in silently.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
internal class ExoPlaybackController(
    private val player: Player,
    private val logger: PlaybackLogger,
) : PlaybackController {
    // Dispatchers.Main.immediate so that a state read straight after a command sees the
    // result, rather than a value from before the command was dispatched.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentItem: PlayerMediaItem? = null

    /**
     * Distinguishes a first load from a stall mid-playback. Reset whenever new media is
     * prepared, because the next buffering period is then an initial load again.
     */
    private var hasRenderedFirstFrame = false

    private var isReleased = false

    private val recoveryPolicy = PlaybackRecoveryPolicy()

    /** Reset when playback recovers, so a later unrelated failure gets its own budget. */
    private var recoveryAttempts = 0
    private var recoveryState: RecoveryState? = null
    private var recoveryJob: Job? = null

    private val _state = MutableStateFlow(PlayerState.Empty)
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    /**
     * Produced only while collected, and only emitted when the value actually changes.
     *
     * While playing this yields roughly four updates a second. While paused the readings are
     * identical, so `distinctUntilChanged` suppresses them and nothing downstream is
     * invalidated. A screen that hides its controls simply stops collecting and the polling
     * stops with it.
     */
    override val position: StateFlow<PlaybackPosition> = flow {
        while (true) {
            emit(readPosition())
            delay(POSITION_POLL_INTERVAL_MS)
        }
    }.distinctUntilChanged()
        .stateIn(scope, SharingStarted.WhileSubscribed(), PlaybackPosition.Unknown)

    override val mediaPlayer: Player get() = player

    @MainThread
    override fun currentPosition(): PlaybackPosition = readPosition()

    private val listener = object : Player.Listener {
        /**
         * A single consolidated callback for a batch of changes. Media3 invokes it once
         * after related events have settled, so state is recomputed once per batch instead
         * of once per individual callback.
         */
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_RENDERED_FIRST_FRAME)) {
                hasRenderedFirstFrame = true
            }
            // Playback is running again, so the recovery that got it here is finished and the
            // next unrelated failure starts with a full budget rather than an exhausted one.
            if (player.playbackState == Player.STATE_READY && recoveryState != null) {
                logger.debug("Recovered after $recoveryAttempts attempt(s)")
                clearRecovery()
            }
            publishState()
        }

        override fun onPlayerError(error: PlaybackException) {
            // Logged here rather than in the mapper so that every failure is recorded once,
            // at the point it happens, whether or not anything is observing state.
            logger.error(
                message = "Playback failed: ${error.errorCodeName} for item ${currentItem?.id}",
                cause = error,
            )
            recoverFrom(PlaybackErrorMapper.map(error))
        }
    }

    init {
        player.addListener(listener)
        publishState()
    }

    @MainThread
    override fun setMedia(item: PlayerMediaItem, startPositionMs: Long, playWhenReady: Boolean) =
        command("setMedia") {
            logger.debug("Preparing ${item.id} (${item.streamKind})")
            currentItem = item
            hasRenderedFirstFrame = false
            clearRecovery()

            player.setMediaItem(
                MediaItemFactory.create(item),
                startPositionMs.takeIf { it != PlaybackController.UNSET_START_POSITION }
                    ?: C.TIME_UNSET,
            )
            player.playWhenReady = playWhenReady
            player.prepare()
        }

    @MainThread
    override fun play() = command("play") { player.play() }

    @MainThread
    override fun pause() = command("pause") { player.pause() }

    @MainThread
    override fun stop() = command("stop") {
        player.stop()
        player.clearMediaItems()
        currentItem = null
        hasRenderedFirstFrame = false
    }

    @MainThread
    override fun seekTo(positionMs: Long) = command("seekTo") {
        player.seekTo(positionMs.coerceAtLeast(0L))
    }

    @MainThread
    override fun seekForward() = command("seekForward") { player.seekForward() }

    @MainThread
    override fun seekBack() = command("seekBack") { player.seekBack() }

    @MainThread
    override fun replay() = command("replay") {
        player.seekTo(0L)
        player.play()
    }

    @MainThread
    override fun seekToLiveEdge() = command("seekToLiveEdge") {
        if (player.isCurrentMediaItemLive) {
            // The default position, not the end of the buffer. Seeking to the very edge
            // leaves no margin and stalls immediately; the default position accounts for
            // the stream's target offset.
            player.seekToDefaultPosition()
        }
    }

    @MainThread
    override fun setPlaybackSpeed(speed: Float) = command("setPlaybackSpeed") {
        player.setPlaybackSpeed(speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED))
    }

    @MainThread
    override fun selectVideoTrack(choice: TrackChoice) = command("selectVideoTrack") {
        TrackSelector.apply(player, C.TRACK_TYPE_VIDEO, choice)
    }

    @MainThread
    override fun selectAudioTrack(choice: TrackChoice) = command("selectAudioTrack") {
        TrackSelector.apply(player, C.TRACK_TYPE_AUDIO, choice)
    }

    @MainThread
    override fun selectTextTrack(choice: TrackChoice) = command("selectTextTrack") {
        TrackSelector.apply(player, C.TRACK_TYPE_TEXT, choice)
    }

    @MainThread
    override fun retry() = command("retry") {
        if (player.playerError != null) {
            logger.debug("Retrying ${currentItem?.id}")
            // A viewer asking again is a fresh start, not a continuation of the automatic
            // attempts that already gave up.
            clearRecovery()
            player.prepare()
        }
    }

    @MainThread
    override fun release() {
        if (isReleased) return
        isReleased = true

        logger.debug("Releasing player for ${currentItem?.id}")
        player.removeListener(listener)
        player.release()
        // Cancelled after the player so that no poll can read a released player.
        scope.cancel()
    }

    /**
     * Runs a command and republishes state immediately.
     *
     * `Player.Listener.onEvents` would publish it anyway, but only on the next dispatch:
     * Media3 batches individual callbacks and delivers `onEvents` once they have settled.
     * Publishing synchronously means a control reflects a tap in the same frame rather than
     * one turn of the main looper later. Republishing is free when nothing changed, because
     * `MutableStateFlow` does not emit an equal value.
     */
    private inline fun command(name: String, block: () -> Unit) {
        if (guardReleased(name)) return
        block()
        publishState()
    }

    /**
     * Applies the recovery policy to a failure.
     *
     * Recovery happens here rather than in the screen so that every surface using this
     * player behaves identically, and so that a viewer never sees an error dialog for
     * something the player is already repairing.
     */
    private fun recoverFrom(error: PlayerError) {
        when (val action = recoveryPolicy.decide(error, recoveryAttempts)) {
            is RecoveryAction.RejoinLiveEdge -> {
                logger.warning(
                    "Behind the live window, rejoining " +
                        "(attempt ${action.attempt} of ${action.maxAttempts})",
                )
                beginRecovery(action.attempt, action.maxAttempts, action.reason)
                // Immediate, and to the default position rather than the end of the buffer:
                // the stream is fine and the viewer is simply behind it, so any delay only
                // widens the gap recovery exists to close.
                player.seekToDefaultPosition()
                player.prepare()
            }

            is RecoveryAction.RetryAfter -> {
                logger.warning(
                    "Retrying in ${action.delayMs}ms " +
                        "(attempt ${action.attempt} of ${action.maxAttempts})",
                )
                beginRecovery(action.attempt, action.maxAttempts, action.reason)
                recoveryJob?.cancel()
                recoveryJob = scope.launch {
                    delay(action.delayMs)
                    player.prepare()
                }
            }

            RecoveryAction.Surface -> {
                logger.error("Giving up after $recoveryAttempts recovery attempt(s)")
                clearRecovery()
                publishState()
            }
        }
    }

    private fun beginRecovery(attempt: Int, maxAttempts: Int, reason: RecoveryReason) {
        recoveryAttempts = attempt
        recoveryState = RecoveryState(attempt = attempt, maxAttempts = maxAttempts, reason = reason)
        publishState()
    }

    private fun clearRecovery() {
        recoveryJob?.cancel()
        recoveryJob = null
        recoveryAttempts = 0
        recoveryState = null
    }

    private fun publishState() {
        _state.value = PlayerStateMapper.map(
            player = player,
            mediaItem = currentItem,
            hasRenderedFirstFrame = hasRenderedFirstFrame,
            recovery = recoveryState,
        )
    }

    private fun readPosition(): PlaybackPosition {
        if (isReleased) return PlaybackPosition.Unknown

        return PlaybackPosition(
            positionMs = player.currentPosition.coerceAtLeast(0L),
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
            durationMs = player.duration.let { if (it == C.TIME_UNSET) UNKNOWN_TIME_MS else it },
        )
    }

    /**
     * Commands after [release] are a caller bug, but crashing a viewer's session over a
     * late callback is a worse outcome than logging it. Returns true when the call should
     * be ignored.
     */
    private fun guardReleased(operation: String): Boolean {
        if (isReleased) {
            logger.warning("Ignoring $operation on a released controller")
        }
        return isReleased
    }

    private companion object {
        const val POSITION_POLL_INTERVAL_MS = 250L

        const val MIN_PLAYBACK_SPEED = 0.25f
        const val MAX_PLAYBACK_SPEED = 4f
    }
}
