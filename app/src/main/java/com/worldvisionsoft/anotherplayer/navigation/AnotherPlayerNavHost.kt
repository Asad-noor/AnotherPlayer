package com.worldvisionsoft.anotherplayer.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.worldvisionsoft.anotherplayer.feature.catalog.CatalogRoute
import com.worldvisionsoft.anotherplayer.feature.catalog.catalogScreen
import com.worldvisionsoft.anotherplayer.feature.player.navigateToPlayer
import com.worldvisionsoft.anotherplayer.feature.player.playerScreen

/**
 * The only place that knows about more than one feature. Features expose their destinations
 * and the events they raise; wiring one feature's event to another's destination happens
 * here, so that no feature module depends on another.
 */
@Composable
fun AnotherPlayerNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = CatalogRoute,
        modifier = modifier,
    ) {
        catalogScreen(
            onMediaSelected = navController::navigateToPlayer,
        )
        playerScreen(
            onBack = navController::popBackStack,
        )
    }
}
