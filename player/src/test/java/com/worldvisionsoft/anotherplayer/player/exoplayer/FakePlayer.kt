package com.worldvisionsoft.anotherplayer.player.exoplayer

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * A controllable [Player] built on Media3's [SimpleBasePlayer].
 *
 * This is a real `Player` implementation, not a mock. A mocked player would only prove that
 * the mapper calls the methods the test author expected it to call, which tests the test.
 * Driving an actual implementation means the mapper is exercised against the same contract
 * ExoPlayer honours, and the test keeps working when the mapper reads a different property
 * to reach the same answer.
 */
internal class FakePlayer(
    initial: State = idleState(),
) : SimpleBasePlayer(Looper.getMainLooper()) {
    private var currentState: State = initial

    override fun getState(): State = currentState

    /**
     * The fake advertises every command, so it has to honour the ones a test actually calls.
     * Release holds no resources here, but leaving it unimplemented makes `SimpleBasePlayer`
     * reject the call.
     */
    override fun handleRelease(): ListenableFuture<*> = Futures.immediateVoidFuture()

    fun setState(state: State) {
        currentState = state
        invalidateState()
    }

    companion object {
        private const val MEDIA_ITEM_UID = "uid"

        private val allCommands = Player.Commands
            .Builder()
            .addAllCommands()
            .build()

        fun idleState(): State = State
            .Builder()
            .setAvailableCommands(allCommands)
            .setPlaybackState(Player.STATE_IDLE)
            .build()

        /**
         * @param liveConfiguration present makes the item live. Media3 derives liveness from
         *   the window's live configuration rather than from a flag, so this is how a live
         *   stream is expressed.
         */
        fun state(
            playbackState: Int = Player.STATE_READY,
            playWhenReady: Boolean = false,
            durationUs: Long = 120_000_000L,
            isSeekable: Boolean = true,
            isDynamic: Boolean = false,
            liveConfiguration: MediaItem.LiveConfiguration? = null,
            tracks: Tracks = Tracks.EMPTY,
            playerError: PlaybackException? = null,
            playbackSpeed: Float = 1f,
            videoSize: VideoSize = VideoSize.UNKNOWN,
        ): State {
            val item = MediaItemData
                .Builder(MEDIA_ITEM_UID)
                .setMediaItem(MediaItem.Builder().setMediaId("id").build())
                .setDurationUs(durationUs)
                .setIsSeekable(isSeekable)
                .setIsDynamic(isDynamic)
                .setTracks(tracks)
                .apply { liveConfiguration?.let(::setLiveConfiguration) }
                .build()

            return State
                .Builder()
                .setAvailableCommands(allCommands)
                .setPlaybackState(playbackState)
                .setPlayWhenReady(playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setPlaylist(listOf(item))
                .setCurrentMediaItemIndex(0)
                .setPlayerError(playerError)
                .setPlaybackParameters(PlaybackParameters(playbackSpeed))
                .setVideoSize(videoSize)
                .build()
        }

        fun videoTracks(vararg heights: Int, selectedHeight: Int? = null): Tracks {
            val formats = heights.map { height ->
                Format
                    .Builder()
                    .setId("v$height")
                    .setSampleMimeType(androidx.media3.common.MimeTypes.VIDEO_H264)
                    .setWidth(height * 16 / 9)
                    .setHeight(height)
                    .setAverageBitrate(height * 3_000)
                    .setFrameRate(25f)
                    .build()
            }

            return Tracks(
                listOf(
                    Tracks.Group(
                        TrackGroup(*formats.toTypedArray()),
                        true,
                        IntArray(formats.size) { C.FORMAT_HANDLED },
                        BooleanArray(formats.size) { index -> heights[index] == selectedHeight },
                    ),
                ),
            )
        }
    }
}
