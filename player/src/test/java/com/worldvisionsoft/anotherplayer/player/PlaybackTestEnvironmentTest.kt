package com.worldvisionsoft.anotherplayer.player

import androidx.media3.common.Player
import androidx.media3.test.utils.TestExoPlayerBuilder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Establishes that a real ExoPlayer can be built, inspected and released on the JVM.
 *
 * Everything the playback module tests from Phase 3 onwards depends on this working, so it
 * is verified once here rather than being discovered as a failure inside a test that is
 * meant to be checking playback behaviour.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackTestEnvironmentTest {
    @Test
    fun `a player can be built and released without a device`() {
        val player = TestExoPlayerBuilder(ApplicationProvider.getApplicationContext()).build()

        try {
            assertEquals(Player.STATE_IDLE, player.playbackState)
            assertEquals(false, player.isPlaying)
        } finally {
            player.release()
        }
    }
}
