package com.worldvisionsoft.anotherplayer.core.data.catalog

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs against the catalogue that actually ships, not a fixture.
 *
 * The bundled asset is data the application cannot function without, and a typo in it would
 * otherwise surface as an empty screen at runtime. Parsing it here makes that a build
 * failure instead.
 */
@RunWith(AndroidJUnit4::class)
class BundledMediaCatalogRepositoryTest {
    private val repository = BundledMediaCatalogRepository(
        context = ApplicationProvider.getApplicationContext(),
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun `the bundled catalogue parses`() = runTest {
        val catalog = repository.observeCatalog().first()

        assertTrue("the shipped catalogue must not be empty", catalog.collections.isNotEmpty())
        assertTrue(catalog.allMedia.isNotEmpty())
    }

    @Test
    fun `every collection has content and a heading`() = runTest {
        val catalog = repository.observeCatalog().first()

        catalog.collections.forEach { collection ->
            assertTrue("'${collection.id}' has no title", collection.title.isNotBlank())
            assertTrue("'${collection.id}' has no subtitle", collection.subtitle.isNotBlank())
            assertTrue("'${collection.id}' has no media", collection.media.isNotEmpty())
        }
    }

    @Test
    fun `every item carries what the player and the catalogue screen need`() = runTest {
        val catalog = repository.observeCatalog().first()

        catalog.allMedia.forEach { media ->
            assertTrue("'${media.id}' has no title", media.title.isNotBlank())
            assertTrue("'${media.id}' has no synopsis", media.synopsis.isNotBlank())
            assertTrue(
                "'${media.id}' must stream over https",
                media.streamUri.startsWith("https://"),
            )
            // Most of this catalogue is Creative Commons material that requires attribution,
            // so an item without it is a licensing problem rather than a cosmetic one.
            assertTrue("'${media.id}' has no attribution", media.attribution.isNotBlank())
        }
    }

    @Test
    fun `media identifiers are unique across the whole catalogue`() = runTest {
        // Identifiers are the navigation argument, so a duplicate would silently route the
        // viewer to whichever item happened to be found first.
        val ids = repository
            .observeCatalog()
            .first()
            .collections
            .flatMap { it.media }
            .map { it.id }

        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `an item can be looked up by the identifier navigation passes`() = runTest {
        val expected = repository
            .observeCatalog()
            .first()
            .allMedia
            .first()

        val found = repository.findMedia(expected.id)

        assertNotNull(found)
        assertEquals(expected, found)
    }

    @Test
    fun `an unknown identifier resolves to nothing rather than failing`() = runTest {
        assertNull(repository.findMedia("no-such-media"))
    }

    @Test
    fun `the catalogue is parsed once and reused`() = runTest {
        val first = repository.observeCatalog().first()
        val second = repository.observeCatalog().first()

        // Same instance, not merely equal: the asset must not be decoded per subscriber.
        assertTrue(first === second)
    }
}
