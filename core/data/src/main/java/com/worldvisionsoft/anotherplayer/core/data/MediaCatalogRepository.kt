package com.worldvisionsoft.anotherplayer.core.data

import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCatalog
import kotlinx.coroutines.flow.Flow

/**
 * The application's source of playable media.
 *
 * The interface exists even though the only implementation reads a catalogue bundled in the
 * application, because a remote source is added later and the point of the abstraction is
 * that the addition is not a restructuring. See ADR 0006.
 */
interface MediaCatalogRepository {
    fun observeCatalog(): Flow<MediaCatalog>

    suspend fun findMedia(id: String): Media?
}
