package com.worldvisionsoft.anotherplayer.player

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
 * An interface rather than a concrete class so that a view model test can supply a
 * controller it can inspect, without a real player and without a mocking framework.
 *
 * Must be called from the main thread: the returned controller inherits that thread as the
 * only one it may be accessed from.
 */
fun interface PlaybackControllerFactory {
    fun create(): PlaybackController
}
