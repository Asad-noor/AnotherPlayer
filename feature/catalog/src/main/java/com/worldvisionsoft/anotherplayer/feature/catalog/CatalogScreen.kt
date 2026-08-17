package com.worldvisionsoft.anotherplayer.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Placeholder for the browse screen. The catalog list, its view model and the bundled
 * catalog source arrive in Phase 4.
 *
 * It carries a single navigation action so that the graph can actually be exercised rather
 * than only declared, and so that [onMediaSelected] is wired to something real.
 */
@Composable
internal fun CatalogScreen(
    onMediaSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Catalog",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Browsing arrives in Phase 4.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = { onMediaSelected(PLACEHOLDER_MEDIA_ID) }) {
            Text(text = "Open player")
        }
    }
}

private const val PLACEHOLDER_MEDIA_ID = "placeholder"
