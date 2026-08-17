package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.PlaybackException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.worldvisionsoft.anotherplayer.player.model.PlayerError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The mapping itself is a pure function, but constructing a `PlaybackException` timestamps
 * it from `SystemClock`, so an Android runtime is needed to build the inputs.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackErrorMapperTest {
    @Test
    fun `maps every documented error code to its category`() {
        val expectations = mapOf(
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW to PlayerError.BehindLiveWindow::class,
            PlaybackException.ERROR_CODE_TIMEOUT to PlayerError.Timeout::class,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT to
                PlayerError.Timeout::class,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED to PlayerError.Network::class,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED to PlayerError.Network::class,
            PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED to PlayerError.Network::class,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS to PlayerError.StreamUnavailable::class,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND to PlayerError.StreamUnavailable::class,
            PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE to
                PlayerError.StreamUnavailable::class,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION to PlayerError.Authentication::class,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED to
                PlayerError.UnsupportedMedia::class,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED to
                PlayerError.UnsupportedMedia::class,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED to
                PlayerError.UnsupportedMedia::class,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED to
                PlayerError.UnsupportedMedia::class,
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED to PlayerError.Decoder::class,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED to PlayerError.Decoder::class,
            PlaybackException.ERROR_CODE_DECODING_FAILED to PlayerError.Decoder::class,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES to
                PlayerError.Decoder::class,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED to PlayerError.Decoder::class,
            PlaybackException.ERROR_CODE_UNSPECIFIED to PlayerError.Unknown::class,
            PlaybackException.ERROR_CODE_REMOTE_ERROR to PlayerError.Unknown::class,
            PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK to PlayerError.Unknown::class,
        )

        expectations.forEach { (errorCode, expected) ->
            val mapped = PlaybackErrorMapper.map(exceptionWith(errorCode))

            assertEquals(
                "error code $errorCode mapped to the wrong category",
                expected,
                mapped::class,
            )
        }
    }

    @Test
    fun `falls back to the category block for a code it does not know`() {
        // Media3 adds codes to these blocks over time. An unrecognised code should land in a
        // sensible category rather than collapsing to unknown.
        assertTrue(PlaybackErrorMapper.map(exceptionWith(2_998)) is PlayerError.Network)
        assertTrue(PlaybackErrorMapper.map(exceptionWith(3_998)) is PlayerError.UnsupportedMedia)
        assertTrue(PlaybackErrorMapper.map(exceptionWith(4_998)) is PlayerError.Decoder)
        assertTrue(PlaybackErrorMapper.map(exceptionWith(6_998)) is PlayerError.Authentication)
        assertTrue(PlaybackErrorMapper.map(exceptionWith(9_998)) is PlayerError.Unknown)
    }

    @Test
    fun `classifies retryability by whether retrying could plausibly succeed`() {
        val retryable = listOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        )
        val notRetryable = listOf(
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        )

        retryable.forEach {
            assertTrue(
                "$it should be retryable",
                PlaybackErrorMapper.map(exceptionWith(it)).isRetryable,
            )
        }
        notRetryable.forEach {
            assertFalse(
                "$it should not be retryable",
                PlaybackErrorMapper.map(exceptionWith(it)).isRetryable,
            )
        }
    }

    @Test
    fun `preserves the diagnostics needed to investigate a failure`() {
        val cause = IllegalStateException("socket closed")
        val exception = PlaybackException(
            "connection lost",
            cause,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        )

        val diagnostics = PlaybackErrorMapper.map(exception).diagnostics

        assertEquals(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            diagnostics.errorCode,
        )
        assertEquals("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED", diagnostics.errorCodeName)
        assertEquals("connection lost", diagnostics.message)
        assertSame(cause, diagnostics.cause)
    }

    // PlaybackException is a Java type, so the message and cause arguments cannot be named.
    private fun exceptionWith(errorCode: Int) = PlaybackException(null, null, errorCode)
}
