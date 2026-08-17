plugins {
    alias(libs.plugins.anotherplayer.android.feature)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.feature.player"
}

// This module owns the player screen: it maps catalog media into the playback module's own
// media type, owns the controller for the screen's lifetime, and handles fullscreen and
// orientation. The reusable pieces live in :player and :player:ui.
dependencies {
    implementation(projects.player)
    implementation(projects.player.ui)
    implementation(projects.core.data)
    implementation(projects.core.designsystem)

    testImplementation(projects.core.testing)
}
