package com.worldvisionsoft.anotherplayer.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Signal400,
    onPrimary = Signal900,
    primaryContainer = Signal600,
    onPrimaryContainer = Color.White,
    secondary = Ink300,
    onSecondary = Ink900,
    background = Ink900,
    onBackground = Ink100,
    surface = Ink800,
    onSurface = Ink100,
    surfaceVariant = Ink700,
    onSurfaceVariant = Ink300,
    outline = Ink600,
    error = Live500,
    onError = Color.White,
    errorContainer = Live900,
    onErrorContainer = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = Signal600,
    onPrimary = Color.White,
    secondary = Ink600,
    background = Color(0xFFF7F8FA),
    onBackground = Ink900,
    surface = Color.White,
    onSurface = Ink900,
    error = Live500,
    onError = Color.White,
)

/**
 * Colours the player needs consistently that Material's scheme has no slot for. Kept
 * deliberately small: anything Material already models belongs in the colour scheme.
 */
data class PlaybackColors(
    val liveIndicator: Color,
    val scrim: Color,
    val bufferedTrack: Color,
    val warning: Color,
)

private val DarkPlaybackColors = PlaybackColors(
    liveIndicator = Live500,
    scrim = Color.Black.copy(alpha = 0.55f),
    bufferedTrack = Ink300.copy(alpha = 0.45f),
    warning = Warning500,
)

// Controls sit over video in either theme, so the scrim stays dark; only the surfaces
// behind the player change.
private val LightPlaybackColors = DarkPlaybackColors.copy(
    bufferedTrack = Ink600.copy(alpha = 0.35f),
)

private val LocalPlaybackColors = staticCompositionLocalOf { DarkPlaybackColors }

object AnotherPlayerTheme {
    val playbackColors: PlaybackColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPlaybackColors.current
}

/**
 * Dark by default. Playback controls sit directly against video, so a light chrome would
 * mean re-tinting the whole player surface for a mode almost nobody watches video in.
 * Dynamic colour is not used for the same reason: the player's palette has to stay
 * predictable against arbitrary video content.
 */
@Composable
fun AnotherPlayerTheme(
    useDarkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val playbackColors = if (useDarkTheme) DarkPlaybackColors else LightPlaybackColors

    CompositionLocalProvider(LocalPlaybackColors provides playbackColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AnotherPlayerTypography,
            content = content,
        )
    }
}
