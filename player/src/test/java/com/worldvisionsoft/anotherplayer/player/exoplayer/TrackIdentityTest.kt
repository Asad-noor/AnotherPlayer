package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The identifier the settings sheet displays has to resolve back to the track it came from.
 * If it does not, the menu entry looks selectable and silently does nothing — a failure that
 * is invisible until someone taps it.
 */
@RunWith(AndroidJUnit4::class)
class TrackIdentityTest {
    @Test
    fun `an identifier resolves back to the track it was derived from`() {
        val tracks = videoTracks(360, 720, 1080)

        tracks.groups.forEachIndexed { groupIndex, group ->
            for (trackIndex in 0 until group.length) {
                val id = trackIdOf(
                    format = group.getTrackFormat(trackIndex),
                    trackType = C.TRACK_TYPE_VIDEO,
                    groupIndex = groupIndex,
                    trackIndex = trackIndex,
                )

                val located = tracks.locate(id, C.TRACK_TYPE_VIDEO)

                assertNotNull("'$id' did not resolve", located)
                assertEquals(trackIndex, located!!.trackIndex)
            }
        }
    }

    @Test
    fun `tracks without their own identifier still resolve, by position`() {
        // A stream is not required to name its tracks, and the positional fallback is what
        // keeps those selectable at all.
        val unnamed = Format
            .Builder()
            .setSampleMimeType(MimeTypes.VIDEO_H264)
            .setWidth(1280)
            .setHeight(720)
            .build()
        val tracks = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(unnamed),
                    true,
                    intArrayOf(C.FORMAT_HANDLED),
                    booleanArrayOf(true),
                ),
            ),
        )

        val id = trackIdOf(unnamed, C.TRACK_TYPE_VIDEO, groupIndex = 0, trackIndex = 0)

        assertEquals("${C.TRACK_TYPE_VIDEO}:0:0", id)
        assertNotNull(tracks.locate(id, C.TRACK_TYPE_VIDEO))
    }

    @Test
    fun `an identifier from a stream that has changed resolves to nothing`() {
        // Happens legitimately when a selection is restored against a different track list.
        // Returning null is what lets the selector fall back to automatic instead of pinning
        // a track that no longer exists.
        assertNull(videoTracks(720).locate("no-such-track", C.TRACK_TYPE_VIDEO))
    }

    @Test
    fun `an identifier is not confused with the same one in another track type`() {
        assertNull(videoTracks(720).locate("v720", C.TRACK_TYPE_AUDIO))
    }

    private fun videoTracks(vararg heights: Int): Tracks {
        val formats = heights.map { height ->
            Format
                .Builder()
                .setId("v$height")
                .setSampleMimeType(MimeTypes.VIDEO_H264)
                .setWidth(height * 16 / 9)
                .setHeight(height)
                .build()
        }
        return Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(*formats.toTypedArray()),
                    true,
                    IntArray(formats.size) { C.FORMAT_HANDLED },
                    BooleanArray(formats.size) { false },
                ),
            ),
        )
    }
}
