package com.worldvisionsoft.anotherplayer.feature.player

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import com.worldvisionsoft.anotherplayer.player.ui.PlayerSettingsSheet
import com.worldvisionsoft.anotherplayer.player.ui.VideoPlayer
import kotlinx.coroutines.flow.StateFlow

private const val DEFAULT_ASPECT_RATIO = 16f / 9f

@Composable
internal fun PlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val activity = LocalActivity.current

    // Pausing when the screen leaves the foreground, without releasing the player. The
    // effect belongs here rather than in the view model because only the composition knows
    // when this screen in particular stops being visible.
    LifecycleStartEffect(activity) {
        onStopOrDispose {
            // A configuration change stops the activity too. Pausing then would interrupt
            // playback on every rotation — the player survives the change, so there is
            // nothing to pause for, and the viewer would have to press play again.
            if (activity?.isChangingConfigurations != true) {
                viewModel.onScreenStopped()
            }
        }
    }

    // Fullscreen hides the system bars rather than merely growing the video. Leaving them
    // over the picture is what makes a "fullscreen" control feel like it did nothing.
    val window = activity?.window
    DisposableEffect(uiState.isFullscreen, window) {
        val insets = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
        if (uiState.isFullscreen) {
            insets?.hide(WindowInsetsCompat.Type.systemBars())
            insets?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            insets?.show(WindowInsetsCompat.Type.systemBars())
        }
        // Restored on the way out, so leaving the screen never strands the device without
        // its system bars.
        onDispose { insets?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    // Back leaves fullscreen before it leaves the screen, which is what the gesture means
    // once the video is filling the display.
    BackHandler(enabled = uiState.isFullscreen) { viewModel.onToggleFullscreen() }

    PlayerContent(
        uiState = uiState,
        player = viewModel.player,
        positionFlow = viewModel.position,
        onBack = onBack,
        onPlayPause = viewModel::onPlayPauseClicked,
        onSeekTo = viewModel::onSeekTo,
        onSeekBack = viewModel::onSeekBack,
        onSeekForward = viewModel::onSeekForward,
        onReplay = viewModel::onReplay,
        onGoLive = viewModel::onGoLive,
        onRetry = viewModel::onRetry,
        onOpenSettings = viewModel::onOpenSettings,
        onDismissSettings = viewModel::onDismissSettings,
        onToggleFullscreen = viewModel::onToggleFullscreen,
        onVideoChoice = viewModel::onVideoChoice,
        onAudioChoice = viewModel::onAudioChoice,
        onTextChoice = viewModel::onTextChoice,
        onSpeedChange = viewModel::onSpeedChange,
        onControlsVisibilityChange = viewModel::onControlsVisibilityChange,
        modifier = modifier,
    )
}

@Composable
private fun PlayerContent(
    uiState: PlayerUiState,
    player: Player,
    positionFlow: StateFlow<PlaybackPosition>,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onReplay: () -> Unit,
    onGoLive: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onVideoChoice: (TrackChoice) -> Unit,
    onAudioChoice: (TrackChoice) -> Unit,
    onTextChoice: (TrackChoice) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onControlsVisibilityChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Inline, the player is a piece of content on a page and should clear the status
            // bar like any other. Fullscreen is the opposite: the picture takes the whole
            // display, insets included, which is why the padding is conditional rather than
            // applied once at the top.
            .then(if (uiState.isFullscreen) Modifier else Modifier.statusBarsPadding()),
    ) {
        Box(
            modifier = if (uiState.isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .aspectRatio(
                        uiState.playback.videoDimensions.aspectRatio ?: DEFAULT_ASPECT_RATIO,
                    )
            },
        ) {
            if (uiState.isMediaMissing) {
                MissingMedia(modifier = Modifier.fillMaxSize())
            } else {
                VideoPlayer(
                    player = player,
                    state = uiState.playback,
                    position = rememberPlaybackPosition(
                        positionFlow = positionFlow,
                        // The strongest form of the optimisation: with the controls hidden
                        // nothing renders the position, so nothing collects it and the
                        // player is not polled at all.
                        enabled = uiState.areControlsVisible,
                    ),
                    areControlsVisible = uiState.areControlsVisible,
                    onControlsVisibilityChange = onControlsVisibilityChange,
                    onPlayPause = onPlayPause,
                    onSeekTo = onSeekTo,
                    onSeekBack = onSeekBack,
                    onSeekForward = onSeekForward,
                    onReplay = onReplay,
                    onGoLive = onGoLive,
                    onRetry = onRetry,
                    onOpenSettings = onOpenSettings,
                    onToggleFullscreen = onToggleFullscreen,
                    isFullscreen = uiState.isFullscreen,
                )
            }

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    // Inline, the container is already inset; applying it again here would
                    // push the control into the middle of the picture.
                    .then(if (uiState.isFullscreen) Modifier.safeDrawingPadding() else Modifier)
                    .padding(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
        }

        // The details panel is the first thing to go in fullscreen: the point of the mode is
        // that nothing competes with the picture.
        uiState.media?.takeUnless { uiState.isFullscreen }?.let { media ->
            MediaDetails(
                media = media,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            )
        }
    }

    if (uiState.areSettingsOpen) {
        PlayerSettingsSheet(
            tracks = uiState.playback.tracks,
            playbackSpeed = uiState.playback.playbackSpeed,
            isLive = uiState.playback.timeline.isLive,
            onVideoChoice = onVideoChoice,
            onAudioChoice = onAudioChoice,
            onTextChoice = onTextChoice,
            onSpeedChange = onSpeedChange,
            onDismiss = onDismissSettings,
        )
    }
}

/**
 * Collects playback position only while [enabled].
 *
 * The controller produces position updates only while its flow is collected, so this is
 * what actually realises that: when the controls hide, this stops collecting and the
 * four-times-a-second polling stops with it.
 */
@Composable
private fun rememberPlaybackPosition(
    positionFlow: StateFlow<PlaybackPosition>,
    enabled: Boolean,
): PlaybackPosition {
    val holder = remember { mutableStateOf(PlaybackPosition.Unknown) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(enabled, positionFlow, lifecycleOwner) {
        if (!enabled) return@LaunchedEffect
        // Collection is also tied to the lifecycle, so a backgrounded screen stops polling
        // even while its controls are nominally visible.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionFlow.collect { holder.value = it }
        }
    }

    return holder.value
}

@Composable
private fun MediaDetails(media: Media, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = media.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        val facts = buildList {
            media.year?.let(::add)
            addAll(media.genres)
        }
        if (facts.isNotEmpty()) {
            Text(
                text = facts.joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = media.synopsis,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Most of this catalogue is Creative Commons material, which requires the credit to
        // be shown rather than buried in a licence file.
        Text(
            text = media.attribution,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun MissingMedia(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "This title is no longer in the catalogue.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
        )
    }
}
