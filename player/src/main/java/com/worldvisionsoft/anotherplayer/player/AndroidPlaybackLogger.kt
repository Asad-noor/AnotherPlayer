package com.worldvisionsoft.anotherplayer.player

import android.util.Log

/**
 * The default logger. Debug messages are dropped unless the tag is explicitly enabled, so a
 * release build stays quiet without every call site having to guard its own statement.
 */
class AndroidPlaybackLogger(
    private val tag: String = DEFAULT_TAG,
) : PlaybackLogger {
    override fun debug(message: String) {
        if (Log.isLoggable(tag, Log.DEBUG)) {
            Log.d(tag, message)
        }
    }

    override fun warning(message: String, cause: Throwable?) {
        Log.w(tag, message, cause)
    }

    override fun error(message: String, cause: Throwable?) {
        Log.e(tag, message, cause)
    }

    private companion object {
        const val DEFAULT_TAG = "Playback"
    }
}
