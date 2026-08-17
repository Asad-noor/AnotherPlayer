package com.worldvisionsoft.anotherplayer.feature.player

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data class PlayerRoute(
    val mediaId: String,
)

fun NavController.navigateToPlayer(mediaId: String) = navigate(PlayerRoute(mediaId))

fun NavGraphBuilder.playerScreen(onBack: () -> Unit) {
    composable<PlayerRoute> {
        PlayerScreen(onBack = onBack)
    }
}
