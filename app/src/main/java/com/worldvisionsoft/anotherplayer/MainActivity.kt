package com.worldvisionsoft.anotherplayer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.worldvisionsoft.anotherplayer.core.designsystem.theme.AnotherPlayerTheme
import com.worldvisionsoft.anotherplayer.navigation.AnotherPlayerNavHost
import dagger.hilt.android.AndroidEntryPoint

/**
 * The application's single activity.
 *
 * No `configChanges` are declared. The player survives recreation because it is owned by a
 * view model rather than by the activity, and suppressing configuration changes would also
 * suppress the resource updates that come with them. See ADR 0003.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The bar styles are pinned to dark rather than left to follow the system theme.
        // enableEdgeToEdge() picks the icon appearance from the system setting, but this
        // app is always dark, so on a light-themed device the status bar would draw dark
        // icons onto a near-black background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            AnotherPlayerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AnotherPlayerNavHost()
                }
            }
        }
    }
}
