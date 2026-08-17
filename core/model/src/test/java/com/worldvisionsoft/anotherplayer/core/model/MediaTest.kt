package com.worldvisionsoft.anotherplayer.core.model

import org.junit.Assert.assertThrows
import org.junit.Test

class MediaTest {
    @Test
    fun `rejects a blank id`() {
        assertThrows(IllegalArgumentException::class.java) {
            media(id = " ")
        }
    }

    @Test
    fun `rejects a blank stream uri`() {
        assertThrows(IllegalArgumentException::class.java) {
            media(streamUri = "")
        }
    }

    @Test
    fun `accepts an item without artwork`() {
        val media = media(artworkUri = null)

        assert(media.artworkUri == null)
    }

    private fun media(
        id: String = "tears-of-steel",
        streamUri: String = "https://example.test/stream.m3u8",
        artworkUri: String? = "https://example.test/artwork.jpg",
    ) = Media(
        id = id,
        title = "Tears of Steel",
        synopsis = "A short film.",
        streamUri = streamUri,
        artworkUri = artworkUri,
        delivery = MediaDelivery.OnDemand,
        format = StreamFormat.Hls,
    )
}
