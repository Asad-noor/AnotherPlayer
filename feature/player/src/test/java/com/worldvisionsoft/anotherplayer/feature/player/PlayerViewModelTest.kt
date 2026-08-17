package com.worldvisionsoft.anotherplayer.feature.player

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.worldvisionsoft.anotherplayer.core.data.MediaCatalogRepository
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCatalog
import com.worldvisionsoft.anotherplayer.core.model.MediaDelivery
import com.worldvisionsoft.anotherplayer.core.model.StreamFormat
import com.worldvisionsoft.anotherplayer.core.testing.MainDispatcherRule
import com.worldvisionsoft.anotherplayer.player.PlaybackController
import com.worldvisionsoft.anotherplayer.player.model.PlaybackPosition
import com.worldvisionsoft.anotherplayer.player.model.PlayerState
import com.worldvisionsoft.anotherplayer.player.model.StreamKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val controller = FakePlaybackController()

    @Test
    fun `resolves the item named by the route and prepares it`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals("tears-of-steel", controller.preparedItem?.id)
        // The catalogue states the format, so the player is told rather than left to infer.
        assertEquals(StreamKind.Hls, controller.preparedItem?.streamKind)
        assertEquals(
            sampleMedia.title,
            viewModel.uiState.value.media
                ?.title,
        )
        assertFalse(viewModel.uiState.value.isResolvingMedia)
    }

    @Test
    fun `reports a missing item instead of preparing nothing`() = runTest {
        val viewModel = viewModel(catalog = FakeCatalogRepository(media = emptyList()))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isMediaMissing)
        assertFalse(viewModel.uiState.value.isResolvingMedia)
        assertEquals(emptyList<String>(), controller.commands)
    }

    @Test
    fun `play and pause follow what the player is currently doing`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.uiState.test {
            skipItems(1)

            viewModel.onPlayPauseClicked()
            controller.emit(PlayerState.Empty.copy(isPlaying = true))
            assertTrue(awaitItem().playback.isPlaying)

            viewModel.onPlayPauseClicked()
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(listOf("setMedia", "play", "pause"), controller.commands)
    }

    @Test
    fun `interacting with the transport brings the controls back`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onControlsVisibilityChange(false)

        viewModel.onSeekForward()

        // Otherwise a viewer who seeks while the controls are hidden gets no feedback that
        // anything happened.
        assertTrue(viewModel.uiState.value.areControlsVisible)
    }

    @Test
    fun `leaving the foreground pauses without releasing the player`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onScreenStopped()

        assertTrue(controller.commands.contains("pause"))
        assertFalse("the player must survive backgrounding", controller.isReleased)
    }

    @Test
    fun `the player is released only when the screen is finally gone`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.callOnCleared()

        assertTrue(controller.isReleased)
    }

    @Test
    fun `playback position is restored after process death`() = runTest {
        val savedState = SavedStateHandle(mapOf("mediaId" to "tears-of-steel"))

        val first = viewModel(savedStateHandle = savedState)
        advanceUntilIdle()
        controller.positionToReport = PlaybackPosition(
            positionMs = 42_000,
            bufferedPositionMs = 50_000,
            durationMs = 734_000,
        )
        first.callOnCleared()

        // A recreated view model receives the same handle, which is what survives the
        // process being killed.
        val restoredController = FakePlaybackController()
        viewModel(savedStateHandle = savedState, controller = restoredController)
        advanceUntilIdle()

        assertEquals(42_000L, restoredController.requestedStartPositionMs)
    }

    @Test
    fun `a first viewing starts from the beginning`() = runTest {
        viewModel()
        advanceUntilIdle()

        assertEquals(
            PlaybackController.UNSET_START_POSITION,
            controller.requestedStartPositionMs,
        )
    }

    /**
     * Creates the view model and keeps a subscriber attached for the duration of the test.
     *
     * `uiState` is published with `WhileSubscribed`, so it does no work at all until
     * something collects it. Without this the state under assertion would never leave its
     * initial value, and a test could pass only because the expected value happens to be
     * the default.
     */
    private fun TestScope.viewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(mapOf("mediaId" to "tears-of-steel")),
        catalog: MediaCatalogRepository = FakeCatalogRepository(listOf(sampleMedia)),
        controller: PlaybackController = this@PlayerViewModelTest.controller,
    ): PlayerViewModel {
        val viewModel = PlayerViewModel(
            savedStateHandle = savedStateHandle,
            catalog = catalog,
            controllerFactory = { controller },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        return viewModel
    }

    private val sampleMedia = Media(
        id = "tears-of-steel",
        title = "Tears of Steel",
        synopsis = "A short film.",
        streamUri = "https://example.test/master.m3u8",
        artworkUri = null,
        delivery = MediaDelivery.OnDemand,
        format = StreamFormat.Hls,
        year = 2012,
        durationSeconds = 734,
        genres = listOf("Science fiction"),
        attribution = "(CC) Blender Foundation — CC BY 3.0",
    )

    private class FakeCatalogRepository(
        private val media: List<Media>,
    ) : MediaCatalogRepository {
        override fun observeCatalog(): Flow<MediaCatalog> = flowOf(MediaCatalog.Empty)

        override suspend fun findMedia(id: String): Media? = media.firstOrNull { it.id == id }
    }
}

/** `onCleared` is protected, and the release behaviour it drives is worth asserting. */
private fun PlayerViewModel.callOnCleared() {
    val method = androidx.lifecycle.ViewModel::class.java.getDeclaredMethod("onCleared")
    method.isAccessible = true
    method.invoke(this)
}
