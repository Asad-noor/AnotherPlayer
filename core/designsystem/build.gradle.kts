plugins {
    alias(libs.plugins.anotherplayer.android.library)
    alias(libs.plugins.anotherplayer.android.compose)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)

    // Artwork is remote, so the loader is part of the component that renders it.
    api(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
}
