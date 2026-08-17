package com.worldvisionsoft.anotherplayer.feature.player

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

/**
 * Routes are serializable types rather than strings, so arguments are checked by the
 * compiler and a destination cannot be navigated to with the wrong shape of data.
 */
@Serializable
data class PlayerRoute(
    val mediaId: String,
)

fun NavController.navigateToPlayer(mediaId: String) = navigate(PlayerRoute(mediaId))

fun NavGraphBuilder.playerScreen(onBack: () -> Unit) {
    composable<PlayerRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<PlayerRoute>()
        PlayerScreen(mediaId = route.mediaId, onBack = onBack)
    }
}
