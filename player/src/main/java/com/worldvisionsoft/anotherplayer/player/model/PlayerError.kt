package com.worldvisionsoft.anotherplayer.player.model

/**
 * A playback failure, categorised by what the application can do about it.
 *
 * Media3's `PlaybackException` does not travel beyond the playback module. It is a
 * diagnostic type with dozens of codes, and leaking it would mean every screen deciding for
 * itself which codes are worth retrying.
 *
 * The categories are chosen to be actionable, not exhaustive. Two failures that lead to the
 * same behaviour and the same explanation do not need separate cases.
 */
sealed interface PlayerError {
    /** Technical detail for logs and bug reports. Never shown to the viewer. */
    val diagnostics: ErrorDiagnostics

    /**
     * Whether retrying the same media could plausibly succeed. Unsupported media and
     * decoder failures cannot: retrying them just fails again more slowly.
     */
    val isRetryable: Boolean

    /** The network could not be reached, or the connection dropped. */
    data class Network(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = true
    }

    /** The stream exists as a URL but the server would not serve it. */
    data class StreamUnavailable(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = true
    }

    /** The container, manifest or codec is not something this device can play. */
    data class UnsupportedMedia(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = false
    }

    /** A decoder failed to initialise or fell over mid-stream. */
    data class Decoder(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = false
    }

    /** Access was refused: content protection, or a request that was not authorised. */
    data class Authentication(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = false
    }

    /** An operation took too long. Distinguished from [Network] because the connection may be fine. */
    data class Timeout(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = true
    }

    /**
     * Playback fell out of the seekable live window, usually after a pause or a long stall.
     *
     * From the viewer's perspective nothing is wrong: the stream is fine and they are still
     * watching it. Recovery is to rejoin at the live edge, so this is presented as a
     * recovery rather than as a failure.
     */
    data class BehindLiveWindow(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = true
    }

    /** Nothing more specific could be determined. Retryable because a retry costs little. */
    data class Unknown(
        override val diagnostics: ErrorDiagnostics,
    ) : PlayerError {
        override val isRetryable = true
    }
}

/**
 * Enough technical detail to diagnose a failure from a log, and nothing that would be shown
 * to a viewer.
 */
data class ErrorDiagnostics(
    /** Media3's error code, retained so a report can be matched to the library's own name for it. */
    val errorCode: Int,
    /** Media3's name for the code, which is far more useful in a log than the number. */
    val errorCodeName: String,
    val message: String?,
    val cause: Throwable?,
)
