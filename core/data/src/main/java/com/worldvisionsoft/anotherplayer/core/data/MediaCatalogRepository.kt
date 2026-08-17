package com.worldvisionsoft.anotherplayer.core.data

import com.worldvisionsoft.anotherplayer.core.model.Media
import kotlinx.coroutines.flow.Flow

/**
 * The application's source of playable media.
 *
 * The interface exists from the outset even though the only implementation reads a bundled
 * catalog, because a remote source is added later and the point of the abstraction is that
 * the addition is not a restructuring. See ADR 0006.
 */
interface MediaCatalogRepository {
    fun observeCatalog(): Flow<List<Media>>

    suspend fun findMedia(id: String): Media?
}
