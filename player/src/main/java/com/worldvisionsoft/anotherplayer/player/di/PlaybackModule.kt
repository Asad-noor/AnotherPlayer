package com.worldvisionsoft.anotherplayer.player.di

import com.worldvisionsoft.anotherplayer.player.AndroidPlaybackLogger
import com.worldvisionsoft.anotherplayer.player.PlaybackControllerFactory
import com.worldvisionsoft.anotherplayer.player.PlaybackLogger
import com.worldvisionsoft.anotherplayer.player.exoplayer.ExoPlaybackControllerFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Note what is not bound here: a [com.worldvisionsoft.anotherplayer.player.PlaybackController].
 * Controllers are created through [PlaybackControllerFactory] so that each screen owns one
 * for exactly as long as it needs it. Binding one in a component would give it that
 * component's lifetime, which for a player means holding a hardware decoder long after the
 * screen using it has gone.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class PlaybackModule {
    /** The factory is stateless, so one instance serves every screen. */
    @Binds
    @Singleton
    abstract fun bindPlaybackControllerFactory(
        implementation: ExoPlaybackControllerFactory,
    ): PlaybackControllerFactory

    companion object {
        /**
         * Stateless, so a single instance is shared rather than allocated per controller.
         * Verbosity is decided by the logger itself rather than by a build flag at the call
         * sites, which keeps playback code free of logging conditionals.
         */
        @Provides
        @Singleton
        fun providePlaybackLogger(): PlaybackLogger = AndroidPlaybackLogger()
    }
}
