package com.worldvisionsoft.anotherplayer.player.model

/**
 * What the viewer asked for, which is not the same as what is currently playing.
 *
 * This distinction is the whole reason track selection was not modelled as a setter. Under
 * [Automatic] the adaptive selector picks a rendition and keeps changing it as bandwidth
 * moves, so "which track is selected" has two answers at once: the one the viewer chose
 * (automatic) and the one playing right now (some specific rendition). A quality menu needs
 * both — it shows "Auto" as chosen and "720p" as current.
 *
 * Pinning a rendition is the viewer's decision to make and their bandwidth to bear, so the
 * choice is remembered rather than being silently overridden the next time conditions
 * change.
 */
sealed interface TrackChoice {
    /** Let adaptive selection choose, and keep choosing. The default. */
    data object Automatic : TrackChoice

    /** Pin one rendition, identified by [VideoTrack.id], [AudioTrack.id] or [TextTrack.id]. */
    data class Specific(
        val trackId: String,
    ) : TrackChoice

    /** Turn this track type off entirely. Meaningful for subtitles. */
    data object Disabled : TrackChoice
}
