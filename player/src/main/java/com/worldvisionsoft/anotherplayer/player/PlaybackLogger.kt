package com.worldvisionsoft.anotherplayer.player

/**
 * Playback diagnostics.
 *
 * Playback is the part of this system whose behaviour is hardest to reconstruct after the
 * fact: buffering, bitrate changes, live offset drift and recovery attempts all happen
 * without user-visible traces. Routing them through an interface means they can be captured
 * in tests, silenced in release builds, or forwarded to a reporting sink, without the call
 * sites changing.
 *
 * Implementations must not log media URIs verbatim: they can carry signed query parameters.
 */
interface PlaybackLogger {
    fun debug(message: String)

    fun warning(message: String, cause: Throwable? = null)

    fun error(message: String, cause: Throwable? = null)

    /** Discards everything. Used in release builds and by tests that do not assert on logs. */
    object None : PlaybackLogger {
        override fun debug(message: String) = Unit

        override fun warning(message: String, cause: Throwable?) = Unit

        override fun error(message: String, cause: Throwable?) = Unit
    }
}
