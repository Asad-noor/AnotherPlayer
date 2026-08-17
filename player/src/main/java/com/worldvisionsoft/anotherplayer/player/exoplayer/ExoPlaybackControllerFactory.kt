package com.worldvisionsoft.anotherplayer.player.exoplayer

import android.content.Context
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.PlaybackControllerFactory
import com.worldvisionsoft.anotherplayer.player.PlaybackLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Builds ExoPlayer-backed controllers. Internal, so nothing outside this module can name
 * the ExoPlayer implementation even though everything depends on it at runtime.
 */
internal class ExoPlaybackControllerFactory
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val logger: PlaybackLogger,
    ) : PlaybackControllerFactory {
        override fun create(): PlaybackController =
            ExoPlaybackController(PlaybackPlayerFactory.create(context), logger)
    }
