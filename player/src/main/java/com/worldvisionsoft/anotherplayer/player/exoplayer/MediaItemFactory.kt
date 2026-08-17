package com.worldvisionsoft.anotherplayer.player.exoplayer

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.worldvisionsoft.anotherplayer.player.model.LiveConfiguration
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.StreamKind

/**
 * Builds Media3 media items from the module's own media type.
 *
 * This is the only place in the codebase that knows a MIME type string. Format decisions
 * scattered across screens are how a player ends up unable to add a new streaming format
 * without touching the user interface.
 *
 * The MIME type is what `DefaultMediaSourceFactory` uses to pick a source implementation, so
 * setting it correctly here is what routes an HLS stream to the HLS source.
 */
internal object MediaItemFactory {
    fun create(item: PlayerMediaItem): MediaItem {
        val builder = MediaItem
            .Builder()
            .setMediaId(item.id)
            .setUri(item.uri)
            .setMediaMetadata(
                MediaMetadata
                    .Builder()
                    .setTitle(item.title)
                    .setArtworkUri(item.artworkUri?.let(Uri::parse))
                    .build(),
            )

        resolveMimeType(item.uri, item.streamKind)?.let(builder::setMimeType)
        item.liveConfiguration?.let { builder.setLiveConfiguration(it.toMedia3()) }

        return builder.build()
    }

    /**
     * Returns the MIME type for [streamKind], or infers one from [uri] when the caller did
     * not specify.
     *
     * Returns null when nothing can be determined, which lets Media3 apply its own
     * inference rather than committing to a guess that would be reported as unsupported
     * media at playback time.
     */
    fun resolveMimeType(uri: String, streamKind: StreamKind): String? = when (streamKind) {
        StreamKind.Hls -> MimeTypes.APPLICATION_M3U8
        StreamKind.Dash -> MimeTypes.APPLICATION_MPD
        StreamKind.Progressive -> null
        StreamKind.Inferred -> inferFromUri(uri)
    }

    /**
     * Inference is a fallback, not the intended path. A manifest served from a URL without
     * a recognisable extension is common, which is why [PlayerMediaItem.streamKind] exists.
     */
    private fun inferFromUri(uri: String): String? {
        val path = uri.substringBefore('?').substringBefore('#').lowercase()
        return when {
            path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            path.endsWith(".mpd") -> MimeTypes.APPLICATION_MPD
            else -> null
        }
    }

    private fun LiveConfiguration.toMedia3(): MediaItem.LiveConfiguration =
        MediaItem.LiveConfiguration
            .Builder()
            .apply {
                targetOffsetMs?.let(::setTargetOffsetMs)
                minOffsetMs?.let(::setMinOffsetMs)
                maxOffsetMs?.let(::setMaxOffsetMs)
            }.build()
}
