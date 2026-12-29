/** Library that contains Compose Multiplatform UI. */
plugins {
    id("quotemate.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(catalog.lib("compose-runtime"))
            implementation(catalog.lib("compose-foundation"))
            implementation(catalog.lib("compose-ui"))
            implementation(catalog.lib("compose-material3"))
        }
    }
}
