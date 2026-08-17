plugins {
    alias(libs.plugins.anotherplayer.android.library)
    alias(libs.plugins.anotherplayer.android.hilt)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.player"
}

// This module deliberately depends on no other module in this project and not on Compose.
// Both are what make it reusable outside this application, and both are enforced by the
// absence of those dependencies here rather than by convention.
dependencies {
    // media3-common is the only Media3 artifact exposed to consumers, because
    // PlaybackController publishes a Player for surface attachment. Everything that decides
    // how playback behaves stays on the implementation path, so no consumer can reach
    // ExoPlayer even though this module is built on it.
    api(libs.media3.common)

    implementation(libs.media3.common.ktx)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.media3.test.utils)
    testImplementation(libs.media3.test.utils.robolectric)
}
