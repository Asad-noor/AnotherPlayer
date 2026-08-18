package com.worldvisionsoft.anotherplayer.core.model

/**
 * A playable item as the application understands it.
 *
 * The playback module does not consume this type. It defines its own media type and the
 * player screen maps between the two, which is what keeps the playback module free of any
 * dependency on this application.
 */
data class Media(
    val id: String,
    val title: String,
    val synopsis: String,
    val streamUri: String,
    val artworkUri: String?,
    val delivery: MediaDelivery,
    val format: StreamFormat,
    val year: Int?,
    val durationSeconds: Int?,
    val genres: List<String>,
    /**
     * Who the work belongs to and under what licence.
     *
     * Carried on every item rather than kept in a footnote: most of this catalogue is
     * Creative Commons material that requires attribution, and rights metadata that travels
     * with the item is also what a real service needs in order to display it correctly.
     */
    val attribution: String,
    /**
     * How far behind the live edge playback should aim to sit, for live items.
     *
     * Declared per item because a stream is not required to state one, and any fallback is
     * necessarily a guess: aim too close to the edge and the stream stalls on every hiccup,
     * too far back and the viewer is behind for no reason. It is also the latency-versus-
     * stability trade-off a product should be able to make deliberately.
     */
    val liveTargetOffsetSeconds: Int? = null,
) {
    init {
        require(id.isNotBlank()) { "Media id must not be blank" }
        require(streamUri.isNotBlank()) { "Media streamUri must not be blank for id '$id'" }
    }

    val isLive: Boolean
        get() = delivery == MediaDelivery.Live
}

/**
 * Whether the item is a fixed recording or an ongoing broadcast. This is catalogue metadata
 * used to present the item before playback begins; once playing, whether the stream is
 * actually live is determined from the player rather than from this value.
 */
enum class MediaDelivery {
    OnDemand,
    Live,
}

enum class StreamFormat {
    Hls,
    Dash,
    Progressive,
}

/** A titled row of related items, as a streaming service presents its catalogue. */
data class MediaCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val media: List<Media>,
)

data class MediaCatalog(
    val collections: List<MediaCollection>,
    /**
     * Editorially chosen items for the hero carousel.
     *
     * Curated rather than derived — "what the service is promoting" is a decision, not the
     * first few rows of the catalogue, and every streaming service treats it that way.
     */
    val featured: List<Media> = emptyList(),
) {
    val allMedia: List<Media>
        get() = collections.flatMap { it.media }.distinctBy { it.id }

    companion object {
        val Empty = MediaCatalog(collections = emptyList(), featured = emptyList())
    }
}
