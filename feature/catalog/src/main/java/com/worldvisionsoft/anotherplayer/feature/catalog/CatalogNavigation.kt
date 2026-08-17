package com.worldvisionsoft.anotherplayer.feature.catalog

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/**
 * Routes are serializable types rather than strings, so arguments are checked by the
 * compiler and a destination cannot be navigated to with the wrong shape of data.
 */
@Serializable
data object CatalogRoute

fun NavGraphBuilder.catalogScreen(onMediaSelected: (String) -> Unit) {
    composable<CatalogRoute> {
        CatalogScreen(onMediaSelected = onMediaSelected)
    }
}
