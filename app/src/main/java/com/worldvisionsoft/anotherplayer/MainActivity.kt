package com.worldvisionsoft.anotherplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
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
        enableEdgeToEdge()
        setContent {
            AnotherPlayerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AnotherPlayerNavHost()
                }
            }
        }
    }
}
