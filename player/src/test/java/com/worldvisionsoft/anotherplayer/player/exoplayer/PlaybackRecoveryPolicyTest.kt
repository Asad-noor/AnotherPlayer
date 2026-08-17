package com.worldvisionsoft.anotherplayer.player.exoplayer

import com.worldvisionsoft.anotherplayer.player.model.ErrorDiagnostics
import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import com.worldvisionsoft.anotherplayer.player.model.RecoveryReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRecoveryPolicyTest {
    private val policy = PlaybackRecoveryPolicy()

    @Test
    fun `falling behind the live window rejoins immediately`() {
        // The stream is fine and the viewer is simply behind it. Any delay widens the gap
        // that recovery exists to close, and a backoff would make it worse each time.
        val action = policy.decide(behindLiveWindow(), attemptsSoFar = 0)

        assertTrue(action is RecoveryAction.RejoinLiveEdge)
        assertEquals(1, (action as RecoveryAction.RejoinLiveEdge).attempt)
        assertEquals(RecoveryReason.BehindLiveWindow, action.reason)
    }

    @Test
    fun `repeatedly falling behind eventually stops rejoining`() {
        // A device that cannot keep up would otherwise loop between rejoining and falling
        // behind, rebuffering forever with no explanation.
        val action = policy.decide(
            behindLiveWindow(),
            attemptsSoFar = PlaybackRecoveryPolicy.MAX_BEHIND_LIVE_ATTEMPTS,
        )

        assertEquals(RecoveryAction.Surface, action)
    }

    @Test
    fun `a network failure is retried with exponential backoff`() {
        val delays = (0 until PlaybackRecoveryPolicy.MAX_NETWORK_ATTEMPTS).map { attempts ->
            (
                policy.decide(
                    network(),
                    attemptsSoFar = attempts,
                ) as RecoveryAction.RetryAfter
            ).delayMs
        }

        // A connection that just failed will not succeed a millisecond later, and retrying
        // in a tight loop turns one failure into a burst of them.
        assertEquals(listOf(1_000L, 2_000L, 4_000L), delays)
    }

    @Test
    fun `a network failure is surfaced once the attempts are spent`() {
        val action = policy.decide(
            network(),
            attemptsSoFar = PlaybackRecoveryPolicy.MAX_NETWORK_ATTEMPTS,
        )

        assertEquals(RecoveryAction.Surface, action)
    }

    @Test
    fun `a timeout is treated as retryable`() {
        assertTrue(policy.decide(error(PlayerError::Timeout), 0) is RecoveryAction.RetryAfter)
    }

    @Test
    fun `failures that cannot succeed on a retry are surfaced immediately`() {
        // Retrying these only makes the viewer wait longer for the same answer.
        val terminal = listOf(
            error(PlayerError::UnsupportedMedia),
            error(PlayerError::Decoder),
            error(PlayerError::Authentication),
        )

        terminal.forEach { error ->
            assertEquals(
                "${error::class.simpleName} must not be retried",
                RecoveryAction.Surface,
                policy.decide(error, attemptsSoFar = 0),
            )
        }
    }

    @Test
    fun `each attempt is reported so the interface can say it is still trying`() {
        // A spinner with no explanation is indistinguishable from a hang.
        val first = policy.decide(network(), attemptsSoFar = 0) as RecoveryAction.RetryAfter
        val second = policy.decide(network(), attemptsSoFar = 1) as RecoveryAction.RetryAfter

        assertEquals(1, first.attempt)
        assertEquals(2, second.attempt)
        assertEquals(PlaybackRecoveryPolicy.MAX_NETWORK_ATTEMPTS, first.maxAttempts)
    }

    private fun behindLiveWindow() = error(PlayerError::BehindLiveWindow)

    private fun network() = error(PlayerError::Network)

    private fun error(create: (ErrorDiagnostics) -> PlayerError) = create(
        ErrorDiagnostics(errorCode = 0, errorCodeName = "TEST", message = null, cause = null),
    )
}
