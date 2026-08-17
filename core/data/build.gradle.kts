plugins {
    alias(libs.plugins.anotherplayer.android.library)
    alias(libs.plugins.anotherplayer.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.core.data"
}

dependencies {
    api(projects.core.model)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
}
