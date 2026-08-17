package com.worldvisionsoft.anotherplayer.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldvisionsoft.anotherplayer.core.designsystem.component.MediaArtwork
import com.worldvisionsoft.anotherplayer.core.model.Media
import com.worldvisionsoft.anotherplayer.core.model.MediaCollection

@Composable
internal fun CatalogScreen(
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CatalogContent(
        uiState = uiState,
        onMediaSelected = onMediaSelected,
        modifier = modifier,
    )
}

@Composable
private fun CatalogContent(
    uiState: CatalogUiState,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (uiState) {
            CatalogUiState.Loading -> CircularProgressIndicator()

            CatalogUiState.Failed -> Text(
                text = "The catalogue could not be loaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            is CatalogUiState.Ready -> CollectionList(
                collections = uiState.collections,
                onMediaSelected = onMediaSelected,
            )
        }
    }
}

@Composable
private fun CollectionList(
    collections: List<MediaCollection>,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Insets are applied as content padding rather than as a margin, so rows scroll under
    // the system bars instead of stopping short of them.
    val insets = WindowInsets.safeDrawing.asPaddingValues()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = insets.calculateTopPadding() + 20.dp,
            bottom = insets.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        item {
            Text(
                text = "AnotherPlayer",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        items(items = collections, key = { it.id }) { collection ->
            CollectionRow(collection = collection, onMediaSelected = onMediaSelected)
        }
    }
}

@Composable
private fun CollectionRow(
    collection: MediaCollection,
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = collection.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = collection.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyRow(
            // Each row keeps its own scroll position, so returning from the player leaves
            // the catalogue where the viewer left it.
            state = rememberLazyListState(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = collection.media, key = { it.id }) { media ->
                MediaCard(media = media, onClick = { onMediaSelected(media.id) })
            }
        }
    }
}

@Composable
private fun MediaCard(
    media: Media,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(168.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            // One description for the whole card: a screen reader should announce a title
            // once, not walk through the artwork and the label separately.
            .semantics(mergeDescendants = true) {
                contentDescription = "${media.title}. ${media.synopsis}"
            },
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column {
            MediaArtwork(
                mediaId = media.id,
                title = media.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            )
            Text(
                text = media.genres.firstOrNull() ?: media.format.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}
