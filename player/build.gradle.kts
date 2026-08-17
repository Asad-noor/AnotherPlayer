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
    implementation(libs.media3.common)
    implementation(libs.media3.common.ktx)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.media3.test.utils)
    testImplementation(libs.media3.test.utils.robolectric)
}
