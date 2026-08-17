package com.worldvisionsoft.anotherplayer.player.exoplayer

import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import com.worldvisionsoft.anotherplayer.player.model.RecoveryReason

/**
 * Decides what to do about a playback failure.
 *
 * A pure function of the error and what has already been tried, so the whole policy — how
 * many times, how long between, and which failures are worth retrying at all — is covered by
 * a table of inputs rather than by provoking real network failures.
 */
internal class PlaybackRecoveryPolicy(
    private val maxNetworkAttempts: Int = MAX_NETWORK_ATTEMPTS,
    private val maxBehindLiveAttempts: Int = MAX_BEHIND_LIVE_ATTEMPTS,
) {
    fun decide(error: PlayerError, attemptsSoFar: Int): RecoveryAction = when {
        error is PlayerError.BehindLiveWindow -> decideBehindLive(attemptsSoFar)

        error.isRetryable -> decideRetry(attemptsSoFar)

        // Unsupported media, decoder and authentication failures cannot succeed on a retry.
        // Retrying them only makes the viewer wait longer for the same answer.
        else -> RecoveryAction.Surface
    }

    private fun decideBehindLive(attemptsSoFar: Int): RecoveryAction {
        // Rejoining is immediate: the stream is fine and the viewer is simply behind it, so
        // a delay would only extend a gap that recovery is meant to close.
        //
        // Bounded all the same. Repeated behind-live failures in quick succession mean the
        // device cannot keep up with the stream, and looping forever would leave it
        // rebuffering indefinitely with no explanation.
        if (attemptsSoFar >= maxBehindLiveAttempts) return RecoveryAction.Surface

        return RecoveryAction.RejoinLiveEdge(
            attempt = attemptsSoFar + 1,
            maxAttempts = maxBehindLiveAttempts,
        )
    }

    private fun decideRetry(attemptsSoFar: Int): RecoveryAction {
        if (attemptsSoFar >= maxNetworkAttempts) return RecoveryAction.Surface

        return RecoveryAction.RetryAfter(
            delayMs = backoffFor(attemptsSoFar),
            attempt = attemptsSoFar + 1,
            maxAttempts = maxNetworkAttempts,
        )
    }

    /**
     * Exponential backoff. A connection that just failed is unlikely to succeed a
     * millisecond later, and retrying in a tight loop turns one failure into a burst of
     * them.
     */
    private fun backoffFor(attemptsSoFar: Int): Long =
        INITIAL_BACKOFF_MS shl attemptsSoFar

    companion object {
        const val MAX_NETWORK_ATTEMPTS = 3
        const val MAX_BEHIND_LIVE_ATTEMPTS = 3
        const val INITIAL_BACKOFF_MS = 1_000L
    }
}

internal sealed interface RecoveryAction {
    /** Seek to the live edge and re-prepare, immediately. */
    data class RejoinLiveEdge(
        val attempt: Int,
        val maxAttempts: Int,
    ) : RecoveryAction {
        val reason = RecoveryReason.BehindLiveWindow
    }

    /** Re-prepare the same media after [delayMs]. */
    data class RetryAfter(
        val delayMs: Long,
        val attempt: Int,
        val maxAttempts: Int,
    ) : RecoveryAction {
        val reason = RecoveryReason.Network
    }

    /** Give up and report the failure to the viewer. */
    data object Surface : RecoveryAction
}
