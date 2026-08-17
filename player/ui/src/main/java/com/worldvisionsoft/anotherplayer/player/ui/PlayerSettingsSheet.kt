package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import com.worldvisionsoft.anotherplayer.player.model.TrackSelectionState

/** The speeds worth offering. Anything finer is a slider nobody uses. */
private val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/**
 * Quality, audio, subtitles and speed.
 *
 * Sections appear only when the stream actually offers a choice: a quality menu with one
 * entry is a control that cannot do anything, and a subtitle list for a stream with no
 * subtitles invites the viewer to look for something that is not there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettingsSheet(
    tracks: TrackSelectionState,
    playbackSpeed: Float,
    isLive: Boolean,
    onVideoChoice: (TrackChoice) -> Unit,
    onAudioChoice: (TrackChoice) -> Unit,
    onTextChoice: (TrackChoice) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            if (tracks.playableVideo.size > 1) {
                section(
                    title = "Quality",
                    options = buildList {
                        add(
                            Option(
                                label = "Auto",
                                // Naming the rendition adaptive selection landed on is the
                                // reason the chosen and the current track are modelled
                                // separately.
                                detail = tracks.selectedVideo?.let { "${it.height}p" },
                                choice = TrackChoice.Automatic,
                            ),
                        )
                        val perHeight = tracks.playableVideo.groupingBy { it.height }.eachCount()
                        tracks.playableVideo.forEach { track ->
                            val bitrate = track.bitrate
                                .takeIf { it > 0 }
                                ?.let { "${it / 1000} kbps" }
                            add(
                                Option(
                                    label = "${track.height}p",
                                    // Where a ladder has two renditions of the same height,
                                    // bitrate is the only thing telling them apart, so it
                                    // stops being optional detail.
                                    detail = if ((perHeight[track.height] ?: 0) > 1) {
                                        bitrate ?: track.id
                                    } else {
                                        bitrate
                                    },
                                    choice = TrackChoice.Specific(track.id),
                                ),
                            )
                        }
                    },
                    selected = tracks.videoChoice,
                    onSelect = onVideoChoice,
                )
            }

            if (tracks.playableAudio.size > 1) {
                section(
                    title = "Audio",
                    options = tracks.playableAudio.map { track ->
                        Option(
                            label = track.label ?: track.language ?: "Track ${track.id}",
                            detail = track.channelCount.takeIf { it > 0 }?.let { "$it channel" },
                            choice = TrackChoice.Specific(track.id),
                        )
                    },
                    selected = tracks.audioChoice,
                    onSelect = onAudioChoice,
                )
            }

            if (tracks.playableText.isNotEmpty()) {
                section(
                    title = "Subtitles",
                    options = buildList {
                        add(Option(label = "Off", detail = null, choice = TrackChoice.Disabled))
                        tracks.playableText.forEach { track ->
                            add(
                                Option(
                                    label = track.label ?: track.language ?: "Track ${track.id}",
                                    detail = null,
                                    choice = TrackChoice.Specific(track.id),
                                ),
                            )
                        }
                    },
                    selected = tracks.textChoice,
                    onSelect = onTextChoice,
                )
            }

            // Speeding up a live stream would only run into the live edge, and slowing it
            // down means falling steadily further behind. Neither is a control worth offering.
            if (!isLive) {
                section(
                    title = "Playback speed",
                    options = PlaybackSpeeds.map { speed ->
                        Option(
                            label = if (speed == 1f) "Normal" else "${speed}x",
                            detail = null,
                            choice = TrackChoice.Specific(speed.toString()),
                        )
                    },
                    selected = TrackChoice.Specific(playbackSpeed.toString()),
                    onSelect = { choice ->
                        (choice as? TrackChoice.Specific)?.trackId?.toFloatOrNull()?.let(
                            onSpeedChange,
                        )
                    },
                )
            }
        }
    }
}

private data class Option(
    val label: String,
    val detail: String?,
    val choice: TrackChoice,
)

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    options: List<Option>,
    selected: TrackChoice,
    onSelect: (TrackChoice) -> Unit,
) {
    item(key = "header-$title") {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        )
    }

    items(
        count = options.size,
        // Keyed by the choice, not by the label. A ladder can carry two renditions at the
        // same height and different bitrates, which produces two options both reading
        // "1080p" — and a duplicate key in a lazy list is a crash, not a cosmetic problem.
        key = { index -> "$title-${options[index].choice}" },
    ) { index ->
        val option = options[index]
        OptionRow(
            option = option,
            isSelected = option.choice == selected,
            onSelect = { onSelect(option.choice) },
            // Grouped so a screen reader announces "2 of 5" rather than reading each row as
            // an unrelated control.
            modifier = Modifier.selectableGroup(),
        )
    }
}

@Composable
private fun OptionRow(
    option: Option,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onSelect,
            ).padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                // Held rather than hidden, so rows do not shift horizontally as the
                // selection moves between them.
                MaterialTheme.colorScheme.surface
            },
        )
        Text(
            text = option.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        option.detail?.let { detail ->
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
