package com.worldvisionsoft.anotherplayer.player.exoplayer

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer

/**
 * Builds the configured [ExoPlayer] that backs a controller.
 *
 * Separate from the controller so that buffering policy and seek behaviour — the decisions
 * that make playback feel the way it does — live in one readable place, and so that tests
 * can drive the controller with a player whose clock and media sources they control.
 *
 * Media3 marks its ExoPlayer-level API as unstable and requires an explicit opt-in. It is
 * granted on this declaration rather than through a module-wide compiler flag, so that the
 * annotation records exactly which code is exposed to API that can change between Media3
 * releases and new code does not inherit the opt-in silently.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
internal object PlaybackPlayerFactory {
    fun create(context: Context): ExoPlayer = ExoPlayer
        .Builder(context)
        .setLoadControl(
            DefaultLoadControl
                .Builder()
                .setBufferDurationsMs(
                    MIN_BUFFER_MS,
                    MAX_BUFFER_MS,
                    BUFFER_FOR_PLAYBACK_MS,
                    BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
                ).build(),
        ).setSeekBackIncrementMs(SEEK_INCREMENT_MS)
        .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
        .build()

    const val SEEK_INCREMENT_MS = 10_000L

    // Media3's defaults are tuned for on-demand playback. These are tighter so that a live
    // stream does not accumulate buffer it can only use by falling further behind the live
    // edge, while still absorbing an ordinary network stall.
    private const val MIN_BUFFER_MS = 15_000
    private const val MAX_BUFFER_MS = 50_000
    private const val BUFFER_FOR_PLAYBACK_MS = 2_500
    private const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 5_000
}
