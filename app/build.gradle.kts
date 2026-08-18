plugins {
    alias(libs.plugins.anotherplayer.android.application)
    alias(libs.plugins.anotherplayer.android.compose)
    alias(libs.plugins.anotherplayer.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer"

    defaultConfig {
        applicationId = "com.worldvisionsoft.anotherplayer"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(projects.feature.catalog)
    implementation(projects.feature.player)
    implementation(projects.core.designsystem)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    // The shared image loader is configured here, at the composition root.
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
}
