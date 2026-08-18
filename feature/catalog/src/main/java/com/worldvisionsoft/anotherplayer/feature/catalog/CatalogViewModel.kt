package com.worldvisionsoft.anotherplayer.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.worldvisionsoft.anotherplayer.core.data.MediaCatalogRepository
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCollection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class CatalogViewModel
    @Inject
    constructor(
        catalog: MediaCatalogRepository,
    ) : ViewModel() {
        val uiState: StateFlow<CatalogUiState> = catalog
            .observeCatalog()
            .map<_, CatalogUiState> {
                CatalogUiState.Ready(collections = it.collections, featured = it.featured)
            }
            // A catalogue that cannot be read is a failed screen, not a crash. Swallowing it
            // silently would leave a permanent spinner, which is worse than an error.
            .catch { emit(CatalogUiState.Failed) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STATE_TIMEOUT_MS),
                initialValue = CatalogUiState.Loading,
            )

        private companion object {
            const val STATE_TIMEOUT_MS = 5_000L
        }
    }

sealed interface CatalogUiState {
    data object Loading : CatalogUiState

    data object Failed : CatalogUiState

    data class Ready(
        val collections: List<MediaCollection>,
        /** Editorially promoted items, rendered as the hero carousel. */
        val featured: List<Media>,
    ) : CatalogUiState
}
