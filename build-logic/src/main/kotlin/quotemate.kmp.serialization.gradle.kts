/** Adds kotlinx.serialization to a multiplatform library. */
plugins {
    id("quotemate.kmp.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    sourceSets {
        commonMain.dependencies { implementation(catalog.lib("kotlinx-serialization-json")) }
    }
}
