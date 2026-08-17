package com.worldvisionsoft.anotherplayer.player.di

import com.worldvisionsoft.anotherplayer.player.AndroidPlaybackLogger
import com.worldvisionsoft.anotherplayer.player.PlaybackLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Note what is not bound here: a [com.worldvisionsoft.anotherplayer.player.PlaybackController].
 * Controllers are created through
 * [com.worldvisionsoft.anotherplayer.player.PlaybackControllerFactory] so that each screen
 * owns one for exactly as long as it needs it. Binding one in a component would give it that
 * component's lifetime, which for a player means holding a hardware decoder long after the
 * screen using it has gone.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object PlaybackModule {
    /**
     * Stateless, so a single instance is shared rather than allocated per controller.
     * Verbosity is decided by the logger itself rather than by a build flag at the call
     * sites, which keeps playback code free of logging conditionals.
     */
    @Provides
    @Singleton
    fun providePlaybackLogger(): PlaybackLogger = AndroidPlaybackLogger()
}
