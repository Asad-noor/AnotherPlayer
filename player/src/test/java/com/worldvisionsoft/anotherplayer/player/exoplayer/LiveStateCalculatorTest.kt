package com.worldvisionsoft.anotherplayer.player.exoplayer

import com.worldvisionsoft.anotherplayer.player.exoplayer.LiveStateCalculator.DEFAULT_TARGET_OFFSET_MS
import com.worldvisionsoft.anotherplayer.player.exoplayer.LiveStateCalculator.LIVE_EDGE_TOLERANCE_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveStateCalculatorTest {
    @Test
    fun `video on demand has no live state at all`() {
        val state = calculate(isLive = false, isDynamic = false)

        // Absence is the signal. A VOD item must not carry live fields with sentinel values
        // that a caller could render.
        assertNull(state)
    }

    @Test
    fun `live content has live state even once the broadcast has ended`() {
        val state = calculate(isLive = true, isDynamic = false)

        assertNotNull(state)
        assertFalse("a finished broadcast must not report as broadcasting", state!!.isBroadcasting)
    }

    @Test
    fun `a finished broadcast is never at the live edge`() {
        // Media3 keeps reporting a finished live stream as live while its window stays
        // seekable. Following that flag alone would leave a live badge on screen after the
        // broadcast ended and offer a jump to an edge that no longer advances.
        val state = calculate(isLive = true, isDynamic = false, liveOffsetMs = 0L)

        assertFalse(state!!.isAtLiveEdge)
        assertFalse(state.canSeekToLiveEdge)
        assertFalse(state.isBehindLiveEdge)
    }

    @Test
    fun `offset oscillating around the target stays at the live edge`() {
        // ExoPlayer adjusts playback speed continuously to converge on the target, so the
        // offset never settles. Without the tolerance band this flips several times a
        // second and the live indicator flickers.
        val target = 5_000L
        val withinBand = listOf(
            target - LIVE_EDGE_TOLERANCE_MS,
            target - 500L,
            target,
            target + 500L,
            target + LIVE_EDGE_TOLERANCE_MS,
        )

        withinBand.forEach { offset ->
            val state =
                calculate(
                    isLive = true,
                    isDynamic = true,
                    liveOffsetMs = offset,
                    targetOffsetMs = target,
                )

            assertTrue("offset $offset should count as the live edge", state!!.isAtLiveEdge)
        }
    }

    @Test
    fun `being closer to live than the target still counts as the live edge`() {
        val state = calculate(
            isLive = true,
            isDynamic = true,
            liveOffsetMs = 0L,
            targetOffsetMs = 30_000L,
        )

        assertTrue(state!!.isAtLiveEdge)
    }

    @Test
    fun `falling clearly behind the target leaves the live edge`() {
        val target = 5_000L
        val state = calculate(
            isLive = true,
            isDynamic = true,
            liveOffsetMs = target + LIVE_EDGE_TOLERANCE_MS + 1,
            targetOffsetMs = target,
        )

        assertFalse(state!!.isAtLiveEdge)
        assertTrue("a viewer behind live should be offered a jump", state.isBehindLiveEdge)
    }

    @Test
    fun `uses a default target when the stream declares none`() {
        val state = calculate(isLive = true, isDynamic = true, targetOffsetMs = null)

        assertEquals(DEFAULT_TARGET_OFFSET_MS, state!!.targetOffsetMs)
    }

    @Test
    fun `treats a non-positive declared target as absent`() {
        val state = calculate(isLive = true, isDynamic = true, targetOffsetMs = 0L)

        assertEquals(DEFAULT_TARGET_OFFSET_MS, state!!.targetOffsetMs)
    }

    @Test
    fun `reports a zero window until one has been measured`() {
        val state = calculate(isLive = true, isDynamic = true, windowDurationMs = null)

        assertEquals(0L, state!!.windowDurationMs)
    }

    @Test
    fun `jumping to live requires both an ongoing broadcast and a seekable item`() {
        val notSeekable = calculate(isLive = true, isDynamic = true, isSeekable = false)
        val seekable = calculate(isLive = true, isDynamic = true, isSeekable = true)

        assertFalse(notSeekable!!.canSeekToLiveEdge)
        assertTrue(seekable!!.canSeekToLiveEdge)
    }

    private fun calculate(
        isLive: Boolean,
        isDynamic: Boolean,
        liveOffsetMs: Long? = 5_000L,
        targetOffsetMs: Long? = 5_000L,
        windowDurationMs: Long? = 60_000L,
        isSeekable: Boolean = true,
    ) = LiveStateCalculator.calculate(
        isLive = isLive,
        isDynamic = isDynamic,
        liveOffsetMs = liveOffsetMs,
        targetOffsetMs = targetOffsetMs,
        windowDurationMs = windowDurationMs,
        isSeekable = isSeekable,
    )
}
