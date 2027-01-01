buildscript {
    dependencies {
        // AGP has Kotlin built in. This chooses its version, which has to match the Compose compiler's.
        classpath(libs.kotlin.gradle.plugin)
    }
}

// Plugins used by the modules. Their versions are in gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
