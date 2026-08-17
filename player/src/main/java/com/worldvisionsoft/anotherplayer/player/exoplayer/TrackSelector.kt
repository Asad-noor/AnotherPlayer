package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice

/**
 * Applies a [TrackChoice] to a player.
 *
 * Media3 expresses a pinned track as an override on the track selection parameters, and
 * automatic selection as the absence of one. That asymmetry is exactly why "Auto" could not
 * be modelled as just another entry in a list: choosing it means removing something rather
 * than setting something.
 */
internal object TrackSelector {
    fun apply(player: Player, trackType: Int, choice: TrackChoice) {
        val parameters = player.trackSelectionParameters
            .buildUpon()
            // Any previous decision for this track type is replaced, never merged. Leaving a
            // stale override in place is how a viewer ends up pinned to a rendition they
            // switched away from.
            .clearOverridesOfType(trackType)
            .setTrackTypeDisabled(trackType, false)

        when (choice) {
            TrackChoice.Automatic -> {
                Unit
            }

            TrackChoice.Disabled -> {
                parameters.setTrackTypeDisabled(trackType, true)
            }

            is TrackChoice.Specific -> {
                val location = player.currentTracks.locate(choice.trackId, trackType)
                if (location == null) {
                    // The stream no longer offers it, which happens when a selection is
                    // restored against a changed track list. Falling back to automatic is
                    // better than pinning nothing and playing silence.
                    return player.applyParameters(parameters.build())
                }
                parameters.setOverrideForType(
                    TrackSelectionOverride(location.group.mediaTrackGroup, location.trackIndex),
                )
            }
        }

        player.applyParameters(parameters.build())
    }

    /**
     * Reads back what the player is actually doing, so a restored or rejected selection is
     * reported honestly rather than as whatever was last asked for.
     */
    fun currentChoice(player: Player, trackType: Int): TrackChoice = when {
        player.trackSelectionParameters.disabledTrackTypes.contains(trackType) -> {
            TrackChoice.Disabled
        }

        else -> {
            val override = player.trackSelectionParameters.overrides.values
                .firstOrNull { it.type == trackType }

            override?.let { resolved ->
                val trackIndex = resolved.trackIndices.firstOrNull() ?: 0
                player.currentTracks
                    .locate(trackType = trackType, group = resolved.mediaTrackGroup)
                    ?.let { (groupIndex, group) ->
                        trackIdOf(
                            format = group.getTrackFormat(trackIndex),
                            trackType = trackType,
                            groupIndex = groupIndex,
                            trackIndex = trackIndex,
                        )
                    }?.let(TrackChoice::Specific)
            } ?: TrackChoice.Automatic
        }
    }

    private fun Player.applyParameters(parameters: TrackSelectionParameters) {
        trackSelectionParameters = parameters
    }
}
