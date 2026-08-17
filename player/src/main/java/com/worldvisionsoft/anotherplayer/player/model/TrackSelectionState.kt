package com.worldvisionsoft.anotherplayer.player.model

/**
 * The tracks the current stream offers and which of them are active.
 *
 * Read-only in this phase: it is what a quality indicator or a track list needs to render.
 * Changing the selection arrives with the track selection user interface, because doing it
 * properly means modelling an automatic option that hands control back to adaptive
 * selection, which is more than an exposed setter.
 */
data class TrackSelectionState(
    val video: List<VideoTrack>,
    val audio: List<AudioTrack>,
    val text: List<TextTrack>,
    /** What the viewer asked for. See [TrackChoice] for why this is not the same question. */
    val videoChoice: TrackChoice = TrackChoice.Automatic,
    val audioChoice: TrackChoice = TrackChoice.Automatic,
    val textChoice: TrackChoice = TrackChoice.Disabled,
) {
    val selectedVideo: VideoTrack?
        get() = video.firstOrNull { it.isSelected }

    val selectedAudio: AudioTrack?
        get() = audio.firstOrNull { it.isSelected }

    val selectedText: TextTrack?
        get() = text.firstOrNull { it.isSelected }

    /** True when the stream offers a choice worth presenting to the viewer. */
    val hasAlternatives: Boolean
        get() = video.size > 1 || audio.size > 1 || text.isNotEmpty()

    /** Renditions the device can actually decode. Offering one it cannot is a broken menu. */
    val playableVideo: List<VideoTrack>
        get() = video.filter { it.isSupported }

    val playableAudio: List<AudioTrack>
        get() = audio.filter { it.isSupported }

    val playableText: List<TextTrack>
        get() = text.filter { it.isSupported }

    companion object {
        val Empty =
            TrackSelectionState(video = emptyList(), audio = emptyList(), text = emptyList())
    }
}

data class VideoTrack(
    val id: String,
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val frameRate: Float,
    val isSelected: Boolean,
    /** False when the device cannot decode this rendition, so it must not be offered. */
    val isSupported: Boolean,
)

data class AudioTrack(
    val id: String,
    val language: String?,
    val label: String?,
    val channelCount: Int,
    val bitrate: Int,
    val isSelected: Boolean,
    val isSupported: Boolean,
)

data class TextTrack(
    val id: String,
    val language: String?,
    val label: String?,
    val isSelected: Boolean,
    val isSupported: Boolean,
)
