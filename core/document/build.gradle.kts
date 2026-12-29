plugins {
    id("quotemate.kmp.library")
}

kotlin {
    android {
        // FileProvider paths live in res/xml.
        androidResources { enable = true }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.core)
        }
    }
}
