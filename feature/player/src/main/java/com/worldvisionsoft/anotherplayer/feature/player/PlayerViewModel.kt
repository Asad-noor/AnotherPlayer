package com.worldvisionsoft.anotherplayer.feature.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.navigation.toRoute
import com.worldvisionsoft.anotherplayer.core.data.MediaCatalogRepository
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.PlaybackControllerFactory
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.TrackChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Owns one [PlaybackController] for the lifetime of the player screen.
 *
 * This is the lifecycle decision the whole architecture rests on. The view model survives
 * configuration changes, so rotating the device costs nothing: playback continues and the
 * buffer is kept. It is cleared when the screen is finally gone, which is where the player —
 * and the scarce hardware decoder it holds — is released. See ADR 0003.
 *
 * Must be constructed on the main thread, which is where Compose obtains it. Media3 requires
 * a player to be touched only from the thread it was built on, and the controller adopts
 * this one.
 */
@HiltViewModel
class PlayerViewModel
    @Inject
    constructor(
        private val savedStateHandle: SavedStateHandle,
        private val catalog: MediaCatalogRepository,
        controllerFactory: PlaybackControllerFactory,
    ) : ViewModel() {
        private val route = savedStateHandle.toRoute<PlayerRoute>()

        private val controller: PlaybackController = controllerFactory.create()

        /** Exposed solely so the rendering surface can attach. Commands go through this class. */
        val player: Player get() = controller.mediaPlayer

        /**
         * Position is passed straight through rather than re-published here. Wrapping it in
         * another `stateIn` would hold a permanent subscription and defeat the point of a flow
         * that only produces while something is watching.
         */
        val position: StateFlow<PlaybackPosition> get() = controller.position

        private val screenState = MutableStateFlow(PlayerScreenState())

        val uiState: StateFlow<PlayerUiState> = combine(
            screenState,
            controller.state,
        ) { screen, playback ->
            PlayerUiState(
                media = screen.media,
                isResolvingMedia = screen.isResolvingMedia,
                isMediaMissing = screen.isMediaMissing,
                areControlsVisible = screen.areControlsVisible,
                areSettingsOpen = screen.areSettingsOpen,
                isFullscreen = screen.isFullscreen,
                playback = playback,
            )
        }.stateIn(
            scope = viewModelScope,
            // Keeps state alive briefly across a configuration change so the screen does not
            // rebuild it from scratch on every rotation.
            started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS),
            initialValue = PlayerUiState(),
        )

        init {
            viewModelScope.launch { prepare() }
        }

        private suspend fun prepare() {
            val media = catalog.findMedia(route.mediaId)

            if (media == null) {
                screenState.update { it.copy(isResolvingMedia = false, isMediaMissing = true) }
                return
            }

            screenState.update { it.copy(media = media, isResolvingMedia = false) }
            controller.setMedia(
                item = media.toPlayerMediaItem(),
                startPositionMs = savedStateHandle[KEY_POSITION_MS]
                    ?: PlaybackController.UNSET_START_POSITION,
                playWhenReady = true,
            )
        }

        fun onPlayPauseClicked() {
            if (uiState.value.playback.isPlaying) controller.pause() else controller.play()
            showControls()
        }

        fun onSeekTo(positionMs: Long) {
            controller.seekTo(positionMs)
            showControls()
        }

        fun onSeekBack() {
            controller.seekBack()
            showControls()
        }

        fun onSeekForward() {
            controller.seekForward()
            showControls()
        }

        fun onReplay() {
            controller.replay()
            showControls()
        }

        fun onRetry() {
            controller.retry()
        }

        /**
         * Returns to the live edge. The controller seeks to the stream's default position
         * rather than the end of the buffer, which would leave no margin and stall at once.
         */
        fun onGoLive() {
            controller.seekToLiveEdge()
            showControls()
        }

        fun onVideoChoice(choice: TrackChoice) {
            controller.selectVideoTrack(choice)
            dismissSettings()
        }

        fun onAudioChoice(choice: TrackChoice) {
            controller.selectAudioTrack(choice)
            dismissSettings()
        }

        fun onTextChoice(choice: TrackChoice) {
            controller.selectTextTrack(choice)
            dismissSettings()
        }

        fun onSpeedChange(speed: Float) {
            controller.setPlaybackSpeed(speed)
            dismissSettings()
        }

        fun onOpenSettings() = screenState.update { it.copy(areSettingsOpen = true) }

        fun onDismissSettings() = dismissSettings()

        /**
         * Fullscreen is a state change within this screen, not a separate destination. A new
         * destination would mean a new view model, a new controller and a fresh buffer — the
         * viewer would watch the stream reload just to make it bigger.
         */
        fun onToggleFullscreen() {
            screenState.update {
                it.copy(
                    isFullscreen = !it.isFullscreen,
                    areControlsVisible = true,
                )
            }
        }

        private fun dismissSettings() = screenState.update { it.copy(areSettingsOpen = false) }

        fun onControlsVisibilityChange(visible: Boolean) {
            screenState.update { it.copy(areControlsVisible = visible) }
        }

        /**
         * Called when the screen leaves the foreground.
         *
         * Playback pauses but the player is not released: it survives so returning to the app
         * resumes instantly rather than paying a full rebuffer. The trade-off is that a hardware
         * decoder stays held, which ADR 0003 records and Phase 9 revisits with measurements.
         */
        fun onScreenStopped() {
            controller.pause()
            rememberPosition()
        }

        override fun onCleared() {
            rememberPosition()
            controller.release()
            super.onCleared()
        }

        /**
         * Survives process death, so a viewer returning to a killed app resumes where they were
         * instead of restarting the item.
         */
        private fun rememberPosition() {
            savedStateHandle[KEY_POSITION_MS] = controller.currentPosition().positionMs
        }

        private fun showControls() = onControlsVisibilityChange(true)

        private data class PlayerScreenState(
            val media: Media? = null,
            val isResolvingMedia: Boolean = true,
            val isMediaMissing: Boolean = false,
            val areControlsVisible: Boolean = true,
            val areSettingsOpen: Boolean = false,
            val isFullscreen: Boolean = false,
        )

        private companion object {
            const val KEY_POSITION_MS = "playbackPositionMs"
            const val STATE_TIMEOUT_MS = 5_000L
        }
    }

/**
 * What the player screen renders.
 *
 * Playback state is carried through rather than copied field by field: the controller is the
 * single source of truth for it, and flattening it here would create a second copy that can
 * drift.
 */
data class PlayerUiState(
    val media: Media? = null,
    val isResolvingMedia: Boolean = true,
    val isMediaMissing: Boolean = false,
    val areControlsVisible: Boolean = true,
    val areSettingsOpen: Boolean = false,
    val isFullscreen: Boolean = false,
    val playback: PlayerState = PlayerState.Empty,
)
