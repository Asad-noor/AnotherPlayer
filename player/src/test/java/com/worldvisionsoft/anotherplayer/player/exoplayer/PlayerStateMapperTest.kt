package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.worldvisionsoft.anotherplayer.player.model.PlaybackState
import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.RecoveryReason
import com.worldvisionsoft.anotherplayer.player.model.RecoveryState
import com.worldvisionsoft.anotherplayer.player.model.StreamKind
import com.worldvisionsoft.anotherplayer.player.model.UNKNOWN_TIME_MS
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerStateMapperTest {
    private val player = FakePlayer()

    private val item = PlayerMediaItem(
        id = "tears-of-steel",
        uri = "https://example.test/master.m3u8",
        streamKind = StreamKind.Hls,
    )

    @After
    fun tearDown() {
        player.release()
    }

    @Test
    fun `an idle player with no media reports nothing playable`() {
        val state = map()

        assertEquals(PlaybackState.Idle, state.playback)
        assertFalse(state.isPlaying)
        assertNull(state.live)
        assertNull(state.error)
        assertEquals(UNKNOWN_TIME_MS, state.timeline.durationMs)
        assertFalse(state.timeline.isSeekable)
    }

    @Test
    fun `buffering before the first frame is an initial load`() {
        player.setState(FakePlayer.state(playbackState = Player.STATE_BUFFERING))

        val state = map(hasRenderedFirstFrame = false)

        assertEquals(PlaybackState.Buffering(isInitial = true), state.playback)
        assertTrue(state.isLoading)
        assertFalse(state.isRebuffering)
    }

    @Test
    fun `buffering after the first frame is a rebuffer`() {
        // The distinction drives presentation: a stall mid-playback should leave the last
        // frame visible rather than replacing it with a loading screen.
        player.setState(FakePlayer.state(playbackState = Player.STATE_BUFFERING))

        val state = map(hasRenderedFirstFrame = true)

        assertEquals(PlaybackState.Buffering(isInitial = false), state.playback)
        assertFalse(state.isLoading)
        assertTrue(state.isRebuffering)
    }

    @Test
    fun `a ready player that wants to play is playing`() {
        player.setState(
            FakePlayer.state(playbackState = Player.STATE_READY, playWhenReady = true),
        )

        val state = map()

        assertEquals(PlaybackState.Ready, state.playback)
        assertTrue(state.isPlaying)
    }

    @Test
    fun `a ready player that is paused is not playing`() {
        player.setState(
            FakePlayer.state(playbackState = Player.STATE_READY, playWhenReady = false),
        )

        val state = map()

        assertEquals(PlaybackState.Ready, state.playback)
        assertFalse(state.isPlaying)
    }

    @Test
    fun `reaching the end is distinct from being idle`() {
        player.setState(FakePlayer.state(playbackState = Player.STATE_ENDED))

        assertEquals(PlaybackState.Ended, map().playback)
    }

    @Test
    fun `on demand media carries a duration and no live state`() {
        player.setState(FakePlayer.state(durationUs = 90_000_000L, isSeekable = true))

        val state = map()

        assertEquals(90_000L, state.timeline.durationMs)
        assertTrue(state.timeline.isSeekable)
        assertFalse(state.timeline.isLive)
        assertNull("on demand media must not carry live state", state.live)
    }

    @Test
    fun `a live stream carries live state`() {
        player.setState(
            FakePlayer.state(
                durationUs = 60_000_000L,
                isDynamic = true,
                liveConfiguration = MediaItem.LiveConfiguration
                    .Builder()
                    .setTargetOffsetMs(4_000L)
                    .build(),
            ),
        )

        val state = map()

        assertTrue(state.timeline.isLive)
        assertNotNull(state.live)
        assertEquals(4_000L, state.live!!.targetOffsetMs)
        assertTrue(state.live.isBroadcasting)
    }

    @Test
    fun `a live stream that stopped broadcasting is still live but no longer broadcasting`() {
        player.setState(
            FakePlayer.state(
                isDynamic = false,
                liveConfiguration = MediaItem.LiveConfiguration.Builder().build(),
            ),
        )

        val state = map()

        assertTrue(state.timeline.isLive)
        assertFalse(state.live!!.isBroadcasting)
        assertFalse(state.live.isAtLiveEdge)
    }

    @Test
    fun `a player error is mapped rather than passed through`() {
        player.setState(
            FakePlayer.state(
                playbackState = Player.STATE_IDLE,
                playerError = PlaybackException(
                    null,
                    null,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                ),
            ),
        )

        val error = map().error

        assertTrue(error is PlayerError.Network)
        assertEquals(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            error!!.diagnostics.errorCode,
        )
    }

    @Test
    fun `video dimensions and speed are reported`() {
        player.setState(
            FakePlayer.state(playbackSpeed = 1.5f, videoSize = VideoSize(1920, 1080)),
        )

        val state = map()

        assertEquals(1.5f, state.playbackSpeed, 0.001f)
        assertEquals(1920, state.videoDimensions.width)
        assertEquals(1080, state.videoDimensions.height)
        assertEquals(16f / 9f, state.videoDimensions.aspectRatio!!, 0.01f)
    }

    @Test
    fun `video tracks are ordered highest quality first with the selection marked`() {
        player.setState(
            FakePlayer.state(tracks = FakePlayer.videoTracks(360, 1080, 720, selectedHeight = 720)),
        )

        val tracks = map().tracks

        assertEquals(listOf(1080, 720, 360), tracks.video.map { it.height })
        assertEquals(720, tracks.selectedVideo?.height)
        assertTrue(tracks.hasAlternatives)
    }

    @Test
    fun `a single rendition is not presented as a choice`() {
        player.setState(
            FakePlayer.state(tracks = FakePlayer.videoTracks(720, selectedHeight = 720)),
        )

        assertFalse(map().tracks.hasAlternatives)
    }

    @Test
    fun `the media item the caller supplied is carried through`() {
        player.setState(FakePlayer.state())

        assertEquals(item, map().mediaItem)
    }

    @Test
    fun `a failure being recovered from is reported as a recovery, not an error`() {
        player.setState(
            FakePlayer.state(
                playbackState = Player.STATE_IDLE,
                playerError = PlaybackException(
                    null,
                    null,
                    PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
                ),
            ),
        )

        val state = map(
            recovery = RecoveryState(
                attempt = 1,
                maxAttempts = 3,
                reason = RecoveryReason.BehindLiveWindow,
            ),
        )

        // Showing a failure for something the player is already repairing makes a working
        // product look broken.
        assertNull(state.error)
        assertTrue(state.isRecovering)
        assertEquals(1, state.recovery?.attempt)
    }

    private fun map(
        hasRenderedFirstFrame: Boolean = false,
        recovery: RecoveryState? = null,
    ) = PlayerStateMapper.map(
        player = player,
        mediaItem = item,
        hasRenderedFirstFrame = hasRenderedFirstFrame,
        recovery = recovery,
    )
}
