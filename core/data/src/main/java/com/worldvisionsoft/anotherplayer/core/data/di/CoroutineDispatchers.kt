package com.worldvisionsoft.anotherplayer.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * Dispatchers are injected rather than referenced directly so that tests can substitute a
 * deterministic scheduler.
 *
 * They live here, in the lowest module that needs them, rather than in a shared
 * infrastructure module created in advance. If a second module needs its own dispatcher
 * that this one does not supply, that is the point to extract them.
 *
 * No main dispatcher is provided: player access is thread-affine and that constraint belongs
 * to the playback module, which owns it.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object CoroutineDispatchersModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
