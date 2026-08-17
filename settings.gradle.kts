pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Project dependencies are declared as projects.core.model rather than project(":core:model"),
// so a mistyped module path fails at configuration time instead of resolving to nothing.
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "AnotherPlayer"

include(":app")

// The playback component. :player has no dependency on any other module in this project,
// and no dependency on Compose; :player:ui adds the Compose surface on top of it.
include(":player")
include(":player:ui")

include(":core:model")
include(":core:data")
include(":core:designsystem")
include(":core:testing")

include(":feature:catalog")
include(":feature:player")
