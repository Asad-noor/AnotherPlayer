package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.MimeTypes
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.worldvisionsoft.anotherplayer.player.model.LiveConfiguration
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.StreamKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaItemFactoryTest {
    @Test
    fun `an explicit stream kind wins over what the uri suggests`() {
        // A manifest is often served from a URL that looks like anything else. When the
        // caller knows the format, inference must not override it.
        val mimeType = MediaItemFactory.resolveMimeType(
            uri = "https://example.test/stream/master",
            streamKind = StreamKind.Hls,
        )

        assertEquals(MimeTypes.APPLICATION_M3U8, mimeType)
    }

    @Test
    fun `infers the format from the uri when the caller does not specify`() {
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            MediaItemFactory.resolveMimeType("https://example.test/a.m3u8", StreamKind.Inferred),
        )
        assertEquals(
            MimeTypes.APPLICATION_MPD,
            MediaItemFactory.resolveMimeType("https://example.test/a.mpd", StreamKind.Inferred),
        )
    }

    @Test
    fun `inference ignores query strings and fragments`() {
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            MediaItemFactory.resolveMimeType(
                uri = "https://example.test/master.m3u8?token=abc&expires=123",
                streamKind = StreamKind.Inferred,
            ),
        )
    }

    @Test
    fun `inference is case insensitive`() {
        assertEquals(
            MimeTypes.APPLICATION_M3U8,
            MediaItemFactory.resolveMimeType(
                "https://example.test/MASTER.M3U8",
                StreamKind.Inferred,
            ),
        )
    }

    @Test
    fun `defers to Media3 rather than guessing when nothing is recognisable`() {
        // Returning null lets Media3 apply its own inference. Committing to a wrong guess
        // surfaces much later as an unsupported-media failure at playback time.
        assertNull(
            MediaItemFactory.resolveMimeType("https://example.test/stream", StreamKind.Inferred),
        )
        assertNull(
            MediaItemFactory.resolveMimeType("https://example.test/a.mp4", StreamKind.Progressive),
        )
    }

    @Test
    fun `carries identity and metadata onto the Media3 item`() {
        val mediaItem = MediaItemFactory.create(
            PlayerMediaItem(
                id = "tears-of-steel",
                uri = "https://example.test/master.m3u8",
                streamKind = StreamKind.Hls,
                title = "Tears of Steel",
                artworkUri = "https://example.test/art.jpg",
            ),
        )

        assertEquals("tears-of-steel", mediaItem.mediaId)
        assertEquals("Tears of Steel", mediaItem.mediaMetadata.title)
        assertEquals(
            "https://example.test/art.jpg",
            mediaItem.mediaMetadata.artworkUri.toString(),
        )
        assertEquals(MimeTypes.APPLICATION_M3U8, mediaItem.localConfiguration?.mimeType)
    }

    @Test
    fun `applies a live configuration override when one is supplied`() {
        val mediaItem = MediaItemFactory.create(
            PlayerMediaItem(
                id = "live",
                uri = "https://example.test/live.m3u8",
                streamKind = StreamKind.Hls,
                liveConfiguration = LiveConfiguration(targetOffsetMs = 3_000L),
            ),
        )

        assertEquals(3_000L, mediaItem.liveConfiguration.targetOffsetMs)
    }

    @Test
    fun `rejects media that could never play`() {
        val blankUri = runCatching { PlayerMediaItem(id = "x", uri = " ") }
        val blankId = runCatching { PlayerMediaItem(id = "", uri = "https://example.test/a.m3u8") }

        assertEquals(true, blankUri.exceptionOrNull() is IllegalArgumentException)
        assertEquals(true, blankId.exceptionOrNull() is IllegalArgumentException)
    }
}
