import com.diffplug.gradle.spotless.SpotlessExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.spotless)
}

/**
 * Rule overrides have to be passed to Spotless explicitly: its ktlint step does not pick up
 * `ktlint_*` keys from .editorconfig, so anything set there is silently ignored.
 *
 * Both rules below are ktlint_official defaults that fight Compose. The first pushes every
 * multiline initialiser onto its own indented line, which makes theme and Compose
 * declarations consistently harder to read. The second splits two-parameter signatures one
 * parameter per line. The rest of ktlint_official is accepted as it comes.
 */
val ktlintRules = mapOf(
    "ktlint_standard_multiline-expression-wrapping" to "disabled",
    "ktlint_standard_function-signature" to "disabled",
    // Composable functions are PascalCase by convention and test names are backticked
    // sentences. Neither is what this rule exists to catch.
    "ktlint_standard_function-naming" to "disabled",
)

// Formatting is applied from the root rather than from a convention plugin so that it also
// covers modules' build scripts and any project that does not use the Android conventions.
subprojects {
    apply(plugin = "com.diffplug.spotless")

    extensions.configure<SpotlessExtension> {
        kotlin {
            target("src/**/*.kt")
            ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintRules)
            trimTrailingWhitespace()
            endWithNewline()
        }
        kotlinGradle {
            target("*.gradle.kts")
            ktlint(libs.versions.ktlint.get()).editorConfigOverride(ktlintRules)
        }
    }
}
