package com.worldvisionsoft.anotherplayer.player.model

/** Sentinel for a duration or position the player cannot report yet. */
const val UNKNOWN_TIME_MS: Long = -1L

/**
 * Playback progress, published separately from [PlayerState].
 *
 * Position changes continuously. Folding it into the main state would emit several times a
 * second and invalidate every consumer of player state at that rate, for a value only the
 * progress bar and the timestamps use.
 */
data class PlaybackPosition(
    val positionMs: Long,
    val bufferedPositionMs: Long,
    val durationMs: Long,
) {
    /**
     * Progress through the current item, or `null` when the duration is unknown — which is
     * normal for a live stream that has not reported a window yet. Callers have to handle
     * the absence rather than render a misleading zero.
     */
    val fraction: Float?
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else null

    val bufferedFraction: Float?
        get() = if (durationMs > 0) {
            (bufferedPositionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        } else {
            null
        }

    companion object {
        val Unknown = PlaybackPosition(
            positionMs = 0L,
            bufferedPositionMs = 0L,
            durationMs = UNKNOWN_TIME_MS,
        )
    }
}
