plugins {
    id("quotemate.kmp.serialization")
    id("quotemate.kmp.room")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}
