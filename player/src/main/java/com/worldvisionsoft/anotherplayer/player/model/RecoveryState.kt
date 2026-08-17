package com.worldvisionsoft.anotherplayer.player.model

/**
 * Playback has failed and is being recovered from automatically.
 *
 * Present instead of [PlayerState.error] while an automatic recovery is in flight. The
 * distinction matters to the viewer: a stream that is reconnecting is not a stream that has
 * stopped, and showing a failure dialog for something the player is already fixing makes a
 * product look broken while it is working.
 *
 * Carrying the attempt count means the interface can say that it is still trying. A spinner
 * with no explanation is indistinguishable from a hang.
 */
data class RecoveryState(
    val attempt: Int,
    val maxAttempts: Int,
    val reason: RecoveryReason,
)

enum class RecoveryReason {
    /**
     * Playback fell out of the seekable live window, usually after a pause or a long stall.
     * Recovery rejoins at the live edge, which from the viewer's side is a brief buffer
     * rather than an error.
     */
    BehindLiveWindow,

    /** A transient network failure. Recovery re-prepares the same media after a delay. */
    Network,
}
