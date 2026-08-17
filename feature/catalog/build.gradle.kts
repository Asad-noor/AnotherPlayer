plugins {
    alias(libs.plugins.anotherplayer.android.feature)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.feature.catalog"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)

    testImplementation(projects.core.testing)
}
