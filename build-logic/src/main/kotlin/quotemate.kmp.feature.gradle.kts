/** A screen module: UI + ViewModel. May depend on core modules, never on another feature. */
plugins {
    id("quotemate.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:designsystem"))
            implementation(catalog.lib("kotlinx-datetime"))
            implementation(catalog.lib("lifecycle-viewmodel-compose"))
            implementation(catalog.lib("lifecycle-runtime-compose"))
            implementation(catalog.lib("koin-compose-viewmodel"))
        }
    }
}
