package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.Format
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks

/**
 * The identity scheme for tracks, shared by the code that reports them and the code that
 * selects them.
 *
 * These two must agree exactly: an identifier the user interface shows but the selector
 * cannot resolve is a menu entry that silently does nothing. Deriving it in one place is
 * what stops them drifting apart.
 *
 * A stream is not required to give its tracks identifiers, so a positional fallback is used.
 * It is stable for as long as the track list is, which is what a selection needs in order to
 * survive recomposition.
 */
internal fun trackIdOf(format: Format, trackType: Int, groupIndex: Int, trackIndex: Int): String =
    format.id ?: "$trackType:$groupIndex:$trackIndex"

/** Where a track lives in Media3's model, which is what an override is expressed in terms of. */
internal data class TrackLocation(
    val group: Tracks.Group,
    val trackIndex: Int,
)

/**
 * Finds the track an identifier refers to, or null if the stream no longer offers it — which
 * happens legitimately when a selection is restored against a stream whose track list has
 * changed.
 */
internal fun Tracks.locate(trackId: String, trackType: Int): TrackLocation? {
    groups.forEachIndexed { groupIndex, group ->
        if (group.type != trackType) return@forEachIndexed

        for (trackIndex in 0 until group.length) {
            val candidate =
                trackIdOf(group.getTrackFormat(trackIndex), trackType, groupIndex, trackIndex)
            if (candidate == trackId) return TrackLocation(group, trackIndex)
        }
    }
    return null
}

/**
 * Finds a group by the underlying Media3 group an override refers to, along with its index —
 * the index being what the identity scheme needs and what an override does not carry.
 */
internal fun Tracks.locate(trackType: Int, group: TrackGroup): IndexedGroup? {
    groups.forEachIndexed { groupIndex, candidate ->
        if (candidate.type == trackType && candidate.mediaTrackGroup == group) {
            return IndexedGroup(groupIndex, candidate)
        }
    }
    return null
}

internal data class IndexedGroup(
    val groupIndex: Int,
    val group: Tracks.Group,
)
