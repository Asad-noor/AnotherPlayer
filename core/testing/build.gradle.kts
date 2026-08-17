plugins {
    alias(libs.plugins.anotherplayer.android.library)
}

android {
    namespace = "com.worldvisionsoft.anotherplayer.core.testing"
}

// Consumed only by test source sets. Dependencies are exposed with api so that a module
// depending on this one does not have to redeclare the test stack.
dependencies {
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
