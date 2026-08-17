package com.worldvisionsoft.anotherplayer.core.data.di

import com.worldvisionsoft.anotherplayer.core.data.MediaCatalogRepository
import com.worldvisionsoft.anotherplayer.core.data.catalog.BundledMediaCatalogRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    /**
     * The binding is the point at which the catalogue's source becomes a decision rather
     * than an assumption. Swapping in a remote implementation is this one line.
     */
    @Binds
    @Singleton
    abstract fun bindMediaCatalogRepository(
        implementation: BundledMediaCatalogRepository,
    ): MediaCatalogRepository
}
