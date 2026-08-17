package com.worldvisionsoft.anotherplayer.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/**
 * Dispatchers are injected rather than referenced directly so that tests can substitute a
 * deterministic scheduler. Media3 requires that the player is only ever touched from the
 * thread it was built on, so no main dispatcher is provided here: player interaction goes
 * through the playback module, which owns that constraint.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object CoroutineDispatchersModule {

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
