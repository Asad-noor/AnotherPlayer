package com.worldvisionsoft.anotherplayer.core.data.catalog

import android.util.Log
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCatalog
import com.worldvisionsoft.anotherplayer.core.model.MediaCollection
import com.worldvisionsoft.anotherplayer.core.model.MediaDelivery
import com.worldvisionsoft.anotherplayer.core.model.StreamFormat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The wire shape of the catalogue, kept separate from the domain model.
 *
 * The separation matters more than it looks: the catalogue becomes a remote document later,
 * and a domain model shaped by whatever a server happens to send is a domain model that
 * changes every time the server does.
 */
@Serializable
internal data class CatalogDto(
    val version: Int,
    val collections: List<CollectionDto>,
    /** Identifiers of items to promote, resolved against the collections below. */
    val featured: List<String> = emptyList(),
)

@Serializable
internal data class CollectionDto(
    val id: String,
    val title: String,
    val subtitle: String,
    val media: List<MediaDto>,
)

@Serializable
internal data class MediaDto(
    val id: String,
    val title: String,
    val synopsis: String,
    @SerialName("streamUri") val streamUri: String,
    val artworkUri: String? = null,
    val format: String,
    val delivery: String,
    val year: Int? = null,
    val durationSeconds: Int? = null,
    val genres: List<String> = emptyList(),
    val attribution: String,
    val liveTargetOffsetSeconds: Int? = null,
)

internal fun CatalogDto.toDomain(): MediaCatalog {
    val resolved = collections
        .map(CollectionDto::toDomain)
        .filter { it.media.isNotEmpty() }
    val byId = resolved.flatMap { it.media }.associateBy { it.id }

    return MediaCatalog(
        collections = resolved,
        // Unknown identifiers are dropped rather than failing the catalogue. A promotion
        // pointing at an item this build cannot play should cost the promotion, not the
        // whole screen.
        featured = featured.mapNotNull(byId::get),
    )
}

private fun CollectionDto.toDomain() = MediaCollection(
    id = id,
    title = title,
    subtitle = subtitle,
    media = media.mapNotNull(MediaDto::toDomainOrNull),
)

/**
 * Drops an item this build cannot play rather than failing the whole catalogue.
 *
 * With a bundled catalogue an unknown format is a mistake in the asset, but the same parser
 * serves a remote document later. A catalogue that lists one entry using a format a shipped
 * client does not understand should cost that entry, not the whole screen.
 */
private fun MediaDto.toDomainOrNull(): Media? {
    val streamFormat = parseFormat(format) ?: return null
    val mediaDelivery = parseDelivery(delivery) ?: return null

    return Media(
        id = id,
        title = title,
        synopsis = synopsis,
        streamUri = streamUri,
        artworkUri = artworkUri,
        delivery = mediaDelivery,
        format = streamFormat,
        year = year,
        durationSeconds = durationSeconds,
        genres = genres,
        attribution = attribution,
        liveTargetOffsetSeconds = liveTargetOffsetSeconds,
    )
}

private fun MediaDto.parseFormat(value: String): StreamFormat? =
    StreamFormat.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: null.also { Log.w(TAG, "Skipping '$id': unsupported stream format '$value'") }

private fun MediaDto.parseDelivery(value: String): MediaDelivery? =
    MediaDelivery.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: null.also { Log.w(TAG, "Skipping '$id': unknown delivery '$value'") }

private const val TAG = "MediaCatalog"
