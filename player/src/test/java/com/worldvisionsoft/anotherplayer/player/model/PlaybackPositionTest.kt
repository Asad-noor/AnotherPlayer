package com.worldvisionsoft.anotherplayer.player.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackPositionTest {
    @Test
    fun `reports progress through an item of known length`() {
        val position =
            PlaybackPosition(positionMs = 30_000, bufferedPositionMs = 45_000, durationMs = 120_000)

        assertEquals(0.25f, position.fraction!!, 0.001f)
        assertEquals(0.375f, position.bufferedFraction!!, 0.001f)
    }

    @Test
    fun `has no progress when the duration is unknown`() {
        // Normal for a live stream that has not reported a window yet. Returning null forces
        // the caller to handle the absence instead of rendering a misleading empty bar.
        val position =
            PlaybackPosition(
                positionMs = 5_000,
                bufferedPositionMs = 9_000,
                durationMs = UNKNOWN_TIME_MS,
            )

        assertNull(position.fraction)
        assertNull(position.bufferedFraction)
    }

    @Test
    fun `clamps a position that runs past the reported duration`() {
        // A live window's duration and position are sampled separately, so the position can
        // briefly exceed the duration. A progress bar must not overflow because of it.
        val position =
            PlaybackPosition(
                positionMs = 130_000,
                bufferedPositionMs = 200_000,
                durationMs = 120_000,
            )

        assertEquals(1f, position.fraction!!, 0.001f)
        assertEquals(1f, position.bufferedFraction!!, 0.001f)
    }

    @Test
    fun `treats a zero duration as unknown rather than dividing by it`() {
        val position = PlaybackPosition(positionMs = 0, bufferedPositionMs = 0, durationMs = 0)

        assertNull(position.fraction)
    }
}
