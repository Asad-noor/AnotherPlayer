package com.worldvisionsoft.anotherplayer.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
        assertEquals(null, media(artworkUri = null).artworkUri)
    }

    @Test
    fun `reports liveness from how the item is delivered`() {
        assertTrue(media(delivery = MediaDelivery.Live).isLive)
        assertFalse(media(delivery = MediaDelivery.OnDemand).isLive)
    }

    @Test
    fun `a catalogue lists each item once even when collections overlap`() {
        // The same title legitimately appears in more than one row. Anything iterating the
        // whole catalogue — lookup by identifier especially — must not see it twice.
        val shared = media(id = "shared")
        val catalog = MediaCatalog(
            collections = listOf(
                collection(id = "a", media = listOf(shared, media(id = "only-in-a"))),
                collection(id = "b", media = listOf(shared)),
            ),
        )

        assertEquals(listOf("shared", "only-in-a"), catalog.allMedia.map { it.id })
    }

    private fun collection(id: String, media: List<Media>) = MediaCollection(
        id = id,
        title = "Collection $id",
        subtitle = "A row of things",
        media = media,
    )

    private fun media(
        id: String = "tears-of-steel",
        streamUri: String = "https://example.test/stream.m3u8",
        artworkUri: String? = null,
        delivery: MediaDelivery = MediaDelivery.OnDemand,
    ) = Media(
        id = id,
        title = "Tears of Steel",
        synopsis = "A short film.",
        streamUri = streamUri,
        artworkUri = artworkUri,
        delivery = delivery,
        format = StreamFormat.Hls,
        year = 2012,
        durationSeconds = 734,
        genres = listOf("Science fiction"),
        attribution = "(CC) Blender Foundation — CC BY 3.0",
    )
}
