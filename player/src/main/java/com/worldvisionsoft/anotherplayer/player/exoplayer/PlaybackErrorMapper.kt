package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.PlaybackException
import com.worldvisionsoft.anotherplayer.player.model.ErrorDiagnostics
import com.worldvisionsoft.anotherplayer.player.model.PlayerError

/**
 * Translates Media3 failures into the application's error model.
 *
 * A pure function of the exception, so the whole mapping is covered by a table of codes and
 * expectations rather than by provoking real failures.
 */
internal object PlaybackErrorMapper {
    fun map(exception: PlaybackException): PlayerError {
        val diagnostics = ErrorDiagnostics(
            errorCode = exception.errorCode,
            errorCodeName = exception.errorCodeName,
            message = exception.message,
            cause = exception.cause,
        )

        return when (exception.errorCode) {
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> {
                PlayerError.BehindLiveWindow(diagnostics)
            }

            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> {
                PlayerError.Timeout(diagnostics)
            }

            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            // Cleartext being blocked is a configuration fault rather than a connectivity
            // one, but from the viewer's position it is indistinguishable: the stream did
            // not load. The distinction that matters is preserved in the diagnostics.
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED,
            -> {
                PlayerError.Network(diagnostics)
            }

            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
            -> {
                PlayerError.StreamUnavailable(diagnostics)
            }

            PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> {
                PlayerError.Authentication(diagnostics)
            }

            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
            -> {
                PlayerError.UnsupportedMedia(diagnostics)
            }

            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            -> {
                PlayerError.Decoder(diagnostics)
            }

            else -> {
                mapByRange(exception.errorCode, diagnostics)
            }
        }
    }

    /**
     * Media3 groups error codes into blocks by category and adds new codes within them over
     * time. Falling back to the block keeps a code introduced in a later release in a
     * sensible category instead of collapsing it to unknown.
     */
    private fun mapByRange(
        errorCode: Int,
        diagnostics: ErrorDiagnostics,
    ): PlayerError = when (errorCode) {
        in IO_CODES -> PlayerError.Network(diagnostics)
        in PARSING_CODES -> PlayerError.UnsupportedMedia(diagnostics)
        in DECODING_CODES -> PlayerError.Decoder(diagnostics)
        in DRM_CODES -> PlayerError.Authentication(diagnostics)
        else -> PlayerError.Unknown(diagnostics)
    }

    private val IO_CODES = 2000..2999
    private val PARSING_CODES = 3000..3999
    private val DECODING_CODES = 4000..4999
    private val DRM_CODES = 6000..6999
}
