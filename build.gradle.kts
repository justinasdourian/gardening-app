plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.spotless)
}

// Formatting and Compose rules for all Kotlin. Fix locally with ./gradlew spotlessApply.
spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint(ktlintVersion).customRuleSets(
            listOf(libs.compose.rules.ktlint.get().toString()),
        )
            // The routes build their view models from the container. Threading it through every nested sheet would
            // add a parameter to each screen for one value. The same goes for the status bar, which only the iPhone
            // needs threaded down to its screens and dialogs. Spotless doesn't pass this on from .editorconfig.
            .editorConfigOverride(
                mapOf(
                    "compose_allowed_composition_locals" to "LocalAppContainer,LocalPhoneVersion,LocalStatusIconClaims",
                ),
            )
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint(ktlintVersion)
    }
}
