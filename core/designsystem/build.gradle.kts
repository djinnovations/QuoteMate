plugins {
    id("quotemate.kmp.compose")
}

kotlin {
    android {
        androidResources { enable = true }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(libs.compose.components.resources)
        }
    }
}

compose.resources {
    packageOfResClass = "com.djphy.quotemate.core.designsystem.resources"
}
