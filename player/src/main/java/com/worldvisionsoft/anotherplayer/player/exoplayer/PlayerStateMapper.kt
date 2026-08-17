package com.worldvisionsoft.anotherplayer.player.exoplayer

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.worldvisionsoft.anotherplayer.player.model.AudioTrack
import com.worldvisionsoft.anotherplayer.player.model.PlaybackState
import com.worldvisionsoft.anotherplayer.player.model.PlaybackTimeline
import com.worldvisionsoft.anotherplayer.player.model.PlayerMediaItem
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.RecoveryState
import com.worldvisionsoft.anotherplayer.player.model.TextTrack
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import com.worldvisionsoft.anotherplayer.player.model.TrackSelectionState
import com.worldvisionsoft.anotherplayer.player.model.UNKNOWN_TIME_MS
import com.worldvisionsoft.anotherplayer.player.model.VideoDimensions
import com.worldvisionsoft.anotherplayer.player.model.VideoTrack

/**
 * Reads a [Player] and produces a complete [PlayerState].
 *
 * A snapshot rather than a reduction over events. Media3 already guarantees the player is
 * internally consistent, so reading it is authoritative; accumulating deltas would create a
 * second state machine that can disagree with the first.
 *
 * Being a function of a `Player` — not of `ExoPlayer` — is also what makes it testable
 * without mocks: Media3's `SimpleBasePlayer` provides a real `Player` implementation whose
 * state a test can drive directly.
 *
 * Media3 marks its ExoPlayer-level API as unstable and requires an explicit opt-in. It is
 * granted on this declaration rather than through a module-wide compiler flag, so that the
 * annotation records exactly which code is exposed to API that can change between Media3
 * releases and new code does not inherit the opt-in silently.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
internal object PlayerStateMapper {
    fun map(
        player: Player,
        mediaItem: PlayerMediaItem?,
        hasRenderedFirstFrame: Boolean,
        recovery: RecoveryState?,
    ): PlayerState {
        val window = player.currentWindowOrNull()
        val isLive = player.isCurrentMediaItemLive
        val isSeekable = player.isCurrentMediaItemSeekable

        return PlayerState(
            playback = player.toPlaybackState(hasRenderedFirstFrame),
            isPlaying = player.isPlaying,
            mediaItem = mediaItem,
            timeline = PlaybackTimeline(
                durationMs = player.duration.orUnknownTime(),
                isSeekable = isSeekable,
                isLive = isLive,
            ),
            live = LiveStateCalculator.calculate(
                isLive = isLive,
                isDynamic = player.isCurrentMediaItemDynamic,
                liveOffsetMs = player.currentLiveOffset.takeIfSet(),
                targetOffsetMs = window?.liveConfiguration?.targetOffsetMs.takeIfSet(),
                windowDurationMs = window?.durationMs.takeIfSet(),
                isSeekable = isSeekable,
            ),
            tracks = player.toTrackSelectionState(),
            // While a recovery is in flight the failure is not the viewer's problem, so it
            // is reported as a recovery rather than as an error. The underlying player error
            // is still set; it is deliberately not surfaced.
            error = if (recovery !=
                null
            ) {
                null
            } else {
                player.playerError?.let(PlaybackErrorMapper::map)
            },
            recovery = recovery,
            playbackSpeed = player.playbackParameters.speed,
            videoDimensions = VideoDimensions(
                width = player.videoSize.width,
                height = player.videoSize.height,
                pixelAspectRatio = player.videoSize.pixelWidthHeightRatio,
            ),
        )
    }

    private fun Player.toPlaybackState(hasRenderedFirstFrame: Boolean): PlaybackState =
        when (playbackState) {
            Player.STATE_IDLE -> PlaybackState.Idle
            Player.STATE_BUFFERING -> PlaybackState.Buffering(isInitial = !hasRenderedFirstFrame)
            Player.STATE_READY -> PlaybackState.Ready
            Player.STATE_ENDED -> PlaybackState.Ended
            else -> PlaybackState.Idle
        }

    /**
     * Reading a window requires a non-empty timeline. Before media is prepared, and after
     * [Player.stop], the timeline is empty and every window-derived value is absent.
     */
    private fun Player.currentWindowOrNull(): Timeline.Window? {
        val timeline = currentTimeline
        if (timeline.isEmpty) return null
        return timeline.getWindow(currentMediaItemIndex, Timeline.Window())
    }

    /**
     * Choices are read back from the player rather than remembered separately, so a
     * selection the player rejected or dropped is reported honestly instead of as whatever
     * was last asked for.
     */
    private fun Player.toTrackSelectionState(): TrackSelectionState =
        currentTracks.toTrackSelectionState(
            videoChoice = TrackSelector.currentChoice(this, C.TRACK_TYPE_VIDEO),
            audioChoice = TrackSelector.currentChoice(this, C.TRACK_TYPE_AUDIO),
            textChoice = TrackSelector.currentChoice(this, C.TRACK_TYPE_TEXT),
        )

    private fun Tracks.toTrackSelectionState(
        videoChoice: TrackChoice,
        audioChoice: TrackChoice,
        textChoice: TrackChoice,
    ): TrackSelectionState {
        val video = mutableListOf<VideoTrack>()
        val audio = mutableListOf<AudioTrack>()
        val text = mutableListOf<TextTrack>()

        groups.forEachIndexed { groupIndex, group ->
            for (trackIndex in 0 until group.length) {
                val format = group.getTrackFormat(trackIndex)
                val id = trackIdOf(format, group.type, groupIndex, trackIndex)
                val isSelected = group.isTrackSelected(trackIndex)
                val isSupported = group.isTrackSupported(trackIndex)

                when (group.type) {
                    C.TRACK_TYPE_VIDEO -> video += VideoTrack(
                        id = id,
                        width = format.width.orZero(),
                        height = format.height.orZero(),
                        bitrate = format.effectiveBitrate(),
                        frameRate = if (format.frameRate ==
                            Format.NO_VALUE.toFloat()
                        ) {
                            0f
                        } else {
                            format.frameRate
                        },
                        isSelected = isSelected,
                        isSupported = isSupported,
                    )

                    C.TRACK_TYPE_AUDIO -> audio += AudioTrack(
                        id = id,
                        language = format.language,
                        label = format.label,
                        channelCount = format.channelCount.orZero(),
                        bitrate = format.effectiveBitrate(),
                        isSelected = isSelected,
                        isSupported = isSupported,
                    )

                    C.TRACK_TYPE_TEXT -> text += TextTrack(
                        id = id,
                        language = format.language,
                        label = format.label,
                        isSelected = isSelected,
                        isSupported = isSupported,
                    )
                }
            }
        }

        return TrackSelectionState(
            // Highest quality first: that is the order a quality menu is read in.
            video = video.sortedByDescending { it.height },
            audio = audio,
            text = text,
            videoChoice = videoChoice,
            audioChoice = audioChoice,
            textChoice = textChoice,
        )
    }

    /** Media3 reports an average where it has one and a peak otherwise. */
    private fun Format.effectiveBitrate(): Int = when {
        averageBitrate != Format.NO_VALUE -> averageBitrate
        peakBitrate != Format.NO_VALUE -> peakBitrate
        else -> 0
    }

    private fun Int.orZero(): Int = if (this == Format.NO_VALUE) 0 else this

    private fun Long.orUnknownTime(): Long = if (this == C.TIME_UNSET) UNKNOWN_TIME_MS else this

    private fun Long?.takeIfSet(): Long? = this?.takeIf { it != C.TIME_UNSET }
}
