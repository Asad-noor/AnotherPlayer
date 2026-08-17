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
) {
    init {
        require(id.isNotBlank()) { "Media id must not be blank" }
        require(streamUri.isNotBlank()) { "Media streamUri must not be blank for id '$id'" }
    }
}

/**
 * Whether the item is a fixed recording or an ongoing broadcast. This is catalog metadata
 * and is used to present the item before playback begins; once playing, whether the stream
 * is actually live is determined from the player rather than from this value.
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
