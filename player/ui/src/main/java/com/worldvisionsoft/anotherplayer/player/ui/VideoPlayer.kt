package com.worldvisionsoft.anotherplayer.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import kotlinx.coroutines.delay

/**
 * A reusable video player surface with transport controls.
 *
 * Stateless: it renders the [state] it is given and reports what the viewer did. It does not
 * create a player, does not release one, and knows nothing about view models, navigation or
 * this application's screens. That is what makes it testable by handing it a state literal,
 * and reusable by a screen that owns playback differently.
 *
 * @param player the Media3 player, needed only so a rendering surface can be attached to it.
 *   Commands go through the callbacks, not through this reference; issuing them directly
 *   would bypass the state this component is rendering.
 * @param areControlsVisible hoisted rather than held internally, because the owner uses it
 *   to decide whether to keep collecting playback position at all.
 *
 * Media3's Compose surface API requires an explicit opt-in, granted here rather than through
 * a module-wide compiler flag so that the annotation records which code is exposed to API
 * that can change between Media3 releases. Android Lint only recognises the androidx form of
 * the annotation, not Kotlin's.
 */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
fun VideoPlayer(
    player: Player,
    state: PlayerState,
    position: PlaybackPosition,
    areControlsVisible: Boolean,
    onControlsVisibilityChange: (Boolean) -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onReplay: () -> Unit,
    onGoLive: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFullscreen: () -> Unit,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    // Controls hide themselves so they stop covering the video, but only while playback is
    // actually running. Hiding them over a paused frame would leave no way back without a
    // blind tap.
    LaunchedEffect(areControlsVisible, state.isPlaying) {
        if (areControlsVisible && state.isPlaying) {
            delay(CONTROLS_AUTO_HIDE_MS)
            onControlsVisibilityChange(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                // No ripple and no indication: this is the video surface, not a button.
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onControlsVisibilityChange(!areControlsVisible) },
            ).semantics {
                contentDescription = if (areControlsVisible) {
                    "Video. Double tap to hide controls."
                } else {
                    "Video. Double tap to show controls."
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // ContentFrame rather than a bare PlayerSurface: it owns the surface, the content
        // scaling and the shutter together. Driving those separately left a stale buffer in
        // a corner of the frame after an orientation change, because the surface was resized
        // without its previous contents being discarded.
        //
        // Fit rather than Crop: letterboxing an unusual aspect ratio is better than silently
        // cropping the frame the director composed.
        ContentFrame(
            player = player,
            // A texture-backed surface rather than a SurfaceView. A SurfaceView keeps its
            // previous buffer when the layout resizes — entering fullscreen or rotating left
            // a frame from the old size stranded in a corner. A TextureView is part of the
            // view hierarchy and resizes with it, at the cost of a little more GPU work and
            // of not supporting protected content. This application plays no protected
            // content, so that cost is not currently paid; adopting DRM would mean revisiting
            // this and solving the resize differently.
            surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        // Read into a local: `error` is a property of a type from another module, so the
        // compiler cannot smart cast it after the null check.
        val error = state.error

        when {
            error != null -> {
                PlayerErrorOverlay(error = error, onRetry = onRetry)
            }

            state.isLoading -> {
                LoadingOverlay()
            }

            else -> {
                // A recovery in progress takes precedence over a plain rebuffer indicator:
                // both are spinners, but only one of them can explain itself.
                val recovery = state.recovery
                when {
                    recovery != null -> RecoveringIndicator(recovery = recovery)
                    state.isRebuffering -> RebufferingIndicator()
                }
                PlayerControls(
                    state = state,
                    position = position,
                    isVisible = areControlsVisible,
                    onPlayPause = onPlayPause,
                    onSeekTo = onSeekTo,
                    onSeekBack = onSeekBack,
                    onSeekForward = onSeekForward,
                    onReplay = onReplay,
                    onGoLive = onGoLive,
                    onOpenSettings = onOpenSettings,
                    onToggleFullscreen = onToggleFullscreen,
                    isFullscreen = isFullscreen,
                    hasSettings = state.tracks.hasAlternatives || state.live == null,
                )
            }
        }
    }
}

private const val CONTROLS_AUTO_HIDE_MS = 3_500L
