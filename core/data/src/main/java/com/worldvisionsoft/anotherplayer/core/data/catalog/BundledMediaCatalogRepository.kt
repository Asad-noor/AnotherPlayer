package com.worldvisionsoft.anotherplayer.core.data.catalog

import android.content.Context
import com.worldvisionsoft.anotherplayer.core.data.MediaCatalogRepository
import com.worldvisionsoft.anotherplayer.core.data.di.IoDispatcher
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the catalogue bundled with the application.
 *
 * A singleton because the parsed catalogue is immutable and shared: parsing it once per
 * screen would be wasted work, and unlike a player it holds no scarce resource and has no
 * lifetime to manage.
 */
@Singleton
internal class BundledMediaCatalogRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) : MediaCatalogRepository {
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = false
        }

        // Guards the first parse so that concurrent screens do not each decode the asset.
        private val loadMutex = Mutex()
        private var cached: MediaCatalog? = null

        override fun observeCatalog(): Flow<MediaCatalog> = flow { emit(loadCatalog()) }

        override suspend fun findMedia(id: String): Media? =
            loadCatalog().allMedia.firstOrNull { it.id == id }

        private suspend fun loadCatalog(): MediaCatalog =
            cached ?: loadMutex.withLock {
                cached ?: withContext(ioDispatcher) { parseAsset() }.also { cached = it }
            }

        private fun parseAsset(): MediaCatalog {
            val raw = context.assets
                .open(CATALOG_ASSET)
                .bufferedReader()
                .use { it.readText() }
            return json.decodeFromString<CatalogDto>(raw).toDomain()
        }

        private companion object {
            const val CATALOG_ASSET = "catalog.json"
        }
    }
