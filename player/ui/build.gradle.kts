plugins {
    alias(libs.plugins.anotherplayer.android.library)
    alias(libs.plugins.anotherplayer.android.compose)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.player.ui"
}

// The reusable player component: stateless composables that render a PlayerState and emit
// events. It knows nothing about view models, navigation, or this application's screens.
dependencies {
    api(projects.player)

    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.media3.ui.compose)

    androidTestImplementation(libs.androidx.test.junit)
}
