import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** The thin Android entry point. All UI and logic live in :shared and below. */
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    compileSdk = catalog.int("androidCompileSdk")

    defaultConfig {
        minSdk = catalog.int("androidMinSdk")
        targetSdk = catalog.int("androidTargetSdk")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}
