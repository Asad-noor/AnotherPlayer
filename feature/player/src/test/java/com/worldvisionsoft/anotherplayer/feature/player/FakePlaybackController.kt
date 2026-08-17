package com.worldvisionsoft.anotherplayer.feature.player

import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A recording [PlaybackController].
 *
 * A fake rather than a mock: it implements the interface honestly, so the tests read as
 * descriptions of behaviour and the compiler tells us when the interface changes. The
 * commands it records are what the view model is asserted to have delegated.
 */
internal class FakePlaybackController : PlaybackController {
    val commands = mutableListOf<String>()
    var preparedItem: PlayerMediaItem? = null
        private set
    var requestedStartPositionMs: Long = PlaybackController.UNSET_START_POSITION
        private set
    var isReleased = false
        private set
    var positionToReport = PlaybackPosition(positionMs = 0, bufferedPositionMs = 0, durationMs = 0)

    private val _state = MutableStateFlow(PlayerState.Empty)
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _position = MutableStateFlow(PlaybackPosition.Unknown)
    override val position: StateFlow<PlaybackPosition> = _position.asStateFlow()

    // The view model hands this to the rendering surface, so it has to be a real Player.
    override val mediaPlayer: Player = object : SimpleBasePlayer(Looper.getMainLooper()) {
        override fun getState(): State = State.Builder().build()
    }

    fun emit(state: PlayerState) {
        _state.value = state
    }

    override fun currentPosition(): PlaybackPosition = positionToReport

    override fun setMedia(item: PlayerMediaItem, startPositionMs: Long, playWhenReady: Boolean) {
        commands += "setMedia"
        preparedItem = item
        requestedStartPositionMs = startPositionMs
    }

    override fun play() {
        commands += "play"
    }

    override fun pause() {
        commands += "pause"
    }

    override fun stop() {
        commands += "stop"
    }

    override fun seekTo(positionMs: Long) {
        commands += "seekTo:$positionMs"
    }

    override fun seekForward() {
        commands += "seekForward"
    }

    override fun seekBack() {
        commands += "seekBack"
    }

    override fun replay() {
        commands += "replay"
    }

    override fun seekToLiveEdge() {
        commands += "seekToLiveEdge"
    }

    override fun setPlaybackSpeed(speed: Float) {
        commands += "setPlaybackSpeed:$speed"
    }

    override fun selectVideoTrack(choice: TrackChoice) {
        commands += "selectVideoTrack:$choice"
    }

    override fun selectAudioTrack(choice: TrackChoice) {
        commands += "selectAudioTrack:$choice"
    }

    override fun selectTextTrack(choice: TrackChoice) {
        commands += "selectTextTrack:$choice"
    }

    override fun retry() {
        commands += "retry"
    }

    override fun release() {
        commands += "release"
        isReleased = true
    }
}
