package com.worldvisionsoft.anotherplayer.player.exoplayer

import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.test.utils.FakeMediaSourceFactory
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.media3.test.utils.robolectric.TestPlayerRunHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.PlaybackLogger
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlaybackState
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.StreamKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/**
 * Drives a real [ExoPlayer] on the JVM through Robolectric, with fake media sources so that
 * playback is deterministic and offline. These cover behaviour that only emerges from an
 * actual player: preparation, the state it publishes, and release.
 */
@RunWith(AndroidJUnit4::class)
class ExoPlaybackControllerTest {
    private lateinit var player: ExoPlayer
    private lateinit var controller: PlaybackController
    private val logger = RecordingPlaybackLogger()

    private val item = PlayerMediaItem(
        id = "tears-of-steel",
        uri = "https://example.test/master.m3u8",
        streamKind = StreamKind.Hls,
    )

    @Before
    fun setUp() {
        player = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext())
            .setMediaSourceFactory(FakeMediaSourceFactory())
            .build()
        controller = ExoPlaybackController(player, logger)
    }

    @After
    fun tearDown() {
        controller.release()
    }

    @Test
    fun `starts idle with nothing prepared`() {
        val state = controller.state.value

        assertEquals(PlaybackState.Idle, state.playback)
        assertFalse(state.isPlaying)
        assertNull(state.mediaItem)
        assertNull(state.error)
    }

    @Test
    fun `preparing media publishes it before playback begins`() {
        controller.setMedia(item)

        assertEquals(item, controller.state.value.mediaItem)
        assertFalse("preparing must not start playback", controller.state.value.isPlaying)
    }

    @Test
    fun `reaches ready once the media has been prepared`() {
        controller.setMedia(item)

        prepareUntilReady()

        assertEquals(PlaybackState.Ready, controller.state.value.playback)
        assertNull(controller.state.value.error)
    }

    @Test
    fun `play and pause are reflected in published state`() {
        controller.setMedia(item)
        prepareUntilReady()

        controller.play()
        assertTrue(controller.state.value.isPlaying)

        controller.pause()
        assertFalse(controller.state.value.isPlaying)
    }

    @Test
    fun `stopping clears the prepared media`() {
        controller.setMedia(item)
        prepareUntilReady()

        controller.stop()

        assertEquals(PlaybackState.Idle, controller.state.value.playback)
        assertNull(controller.state.value.mediaItem)
    }

    @Test
    fun `playback speed is clamped to a usable range`() {
        controller.setMedia(item)
        prepareUntilReady()

        controller.setPlaybackSpeed(100f)
        assertEquals(4f, controller.state.value.playbackSpeed, 0.001f)

        controller.setPlaybackSpeed(0f)
        assertEquals(0.25f, controller.state.value.playbackSpeed, 0.001f)
    }

    @Test
    fun `jumping to live does nothing for on demand media`() {
        controller.setMedia(item)
        prepareUntilReady()
        controller.seekTo(5_000L)

        controller.seekToLiveEdge()

        // A no-op rather than a seek to the default position, which for on-demand media
        // would silently throw the viewer back to the start.
        assertFalse(controller.state.value.timeline.isLive)
        assertNull(controller.state.value.error)
    }

    @Test
    fun `retry does nothing when there is no error`() {
        controller.setMedia(item)
        prepareUntilReady()

        controller.retry()

        assertEquals(PlaybackState.Ready, controller.state.value.playback)
    }

    @Test
    fun `release is idempotent`() {
        controller.release()
        controller.release()

        assertTrue(logger.errors.isEmpty())
    }

    @Test
    fun `commands after release are ignored and reported rather than crashing`() {
        controller.release()

        // A late callback from a lifecycle race should not take down a viewer's session,
        // but it must not pass silently either.
        controller.play()
        controller.setMedia(item)
        controller.seekTo(1_000L)

        assertEquals(listOf("play", "setMedia", "seekTo"), logger.ignoredOperations())
    }

    @Test
    fun `position is produced only while something is collecting it`() {
        controller.setMedia(item)
        prepareUntilReady()

        // Nothing is collecting, so the producer has never run and the flow still holds its
        // initial value. This is the contract that lets a screen stop the polling simply by
        // no longer collecting.
        assertEquals(PlaybackPosition.Unknown, controller.position.value)

        // Collected from a scope rather than runBlocking: this test already runs on the main
        // looper thread, and blocking it would deadlock the producer that needs it.
        val collectorScope = CoroutineScope(Dispatchers.Main.immediate)
        val collector = collectorScope.launch { controller.position.collect { } }
        shadowOf(Looper.getMainLooper()).idle()

        val whileCollected = controller.position.value
        collector.cancel()
        collectorScope.cancel()

        assertNotEquals(PlaybackPosition.Unknown, whileCollected)
        assertEquals(player.duration, whileCollected.durationMs)
    }

    /**
     * Waits for the player to become ready, then drains the main looper.
     *
     * Media3 batches callbacks: `onPlaybackStateChanged` — which the run helper waits on —
     * is delivered before the consolidated `onEvents` that the controller publishes state
     * from. Without draining, the assertion would read state from one dispatch earlier.
     */
    private fun prepareUntilReady() {
        TestPlayerRunHelper.runUntilPlaybackState(player, Player.STATE_READY)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private class RecordingPlaybackLogger : PlaybackLogger {
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()

        override fun debug(message: String) = Unit

        override fun warning(message: String, cause: Throwable?) {
            warnings += message
        }

        override fun error(message: String, cause: Throwable?) {
            errors += message
        }

        fun ignoredOperations(): List<String> = warnings
            .filter { it.startsWith("Ignoring ") }
            .map { it.removePrefix("Ignoring ").substringBefore(" on a released") }
    }
}
