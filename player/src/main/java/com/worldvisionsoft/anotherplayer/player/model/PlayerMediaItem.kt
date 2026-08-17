package com.worldvisionsoft.anotherplayer.player.model

/**
 * What to play, described in the playback module's own vocabulary.
 *
 * This module deliberately does not accept the application's media type. Defining its own
 * is what allows the module to be used by another application, and it forces the mapping to
 * happen once at the screen that owns playback rather than implicitly in several places.
 */
data class PlayerMediaItem(
    val id: String,
    val uri: String,
    val streamKind: StreamKind = StreamKind.Inferred,
    val title: String? = null,
    val artworkUri: String? = null,
    val liveConfiguration: LiveConfiguration? = null,
) {
    init {
        require(id.isNotBlank()) { "PlayerMediaItem id must not be blank" }
        require(uri.isNotBlank()) { "PlayerMediaItem uri must not be blank for id '$id'" }
    }
}

/**
 * How the stream is delivered.
 *
 * [Inferred] leaves the decision to the URI, which is convenient but guesses. Anything that
 * knows the answer should say so: a manifest served from a URL without a recognisable
 * extension is common, and a wrong guess surfaces as an unsupported-media failure much
 * later, at playback time.
 */
sealed interface StreamKind {
    data object Hls : StreamKind

    data object Dash : StreamKind

    data object Progressive : StreamKind

    data object Inferred : StreamKind
}

/**
 * Overrides for how close to the live edge playback should stay.
 *
 * Null values defer to the stream's own configuration, which is usually right. These exist
 * for streams that declare nothing useful, or where the product wants a different trade-off
 * between latency and stability than the broadcaster chose.
 */
data class LiveConfiguration(
    val targetOffsetMs: Long? = null,
    val minOffsetMs: Long? = null,
    val maxOffsetMs: Long? = null,
)
