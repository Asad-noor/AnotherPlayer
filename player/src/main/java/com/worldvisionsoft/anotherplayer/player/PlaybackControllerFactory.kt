package com.worldvisionsoft.anotherplayer.player

import android.content.Context
import com.worldvisionsoft.anotherplayer.player.exoplayer.ExoPlaybackController
import com.worldvisionsoft.anotherplayer.player.exoplayer.PlaybackPlayerFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Creates [PlaybackController] instances.
 *
 * A factory rather than an injected controller, because a player cannot be a singleton: it
 * is heavy, stateful, thread-affine, holds a hardware decoder, and its lifetime has to match
 * a specific screen. A process-scoped instance cannot express "this screen is finished with
 * it", which is how players leak decoders and keep buffering after the viewer has left.
 *
 * Each call returns an independent controller, so two player screens never contend for one.
 *
 * Must be called from the main thread: the returned controller inherits that thread as the
 * only one it may be accessed from.
 */
class PlaybackControllerFactory
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val logger: PlaybackLogger,
    ) {
        fun create(): PlaybackController =
            ExoPlaybackController(PlaybackPlayerFactory.create(context), logger)
    }
