package com.worldvisionsoft.anotherplayer.feature.player

import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.StreamFormat
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.StreamKind

/**
 * The one place the application's media type becomes the playback module's.
 *
 * The playback module defines its own media type rather than accepting this one, which is
 * what allows it to be lifted into another application. The cost is this mapping, and it is
 * deliberately paid once, here, at the screen that owns playback.
 */
internal fun Media.toPlayerMediaItem(): PlayerMediaItem = PlayerMediaItem(
    id = id,
    uri = streamUri,
    // The catalogue states the format, so the player never has to guess it from the URL.
    // Guessing is a fallback for sources that cannot say.
    streamKind = format.toStreamKind(),
    title = title,
    artworkUri = artworkUri,
)

private fun StreamFormat.toStreamKind(): StreamKind = when (this) {
    StreamFormat.Hls -> StreamKind.Hls
    StreamFormat.Dash -> StreamKind.Dash
    StreamFormat.Progressive -> StreamKind.Progressive
}
