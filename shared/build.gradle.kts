plugins {
    id("quotemate.kmp.compose")
    id("quotemate.kmp.serialization")
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "com.djphy.quotemate.shared")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.document)
            implementation(projects.core.designsystem)
            implementation(projects.feature.dashboard)
            implementation(projects.feature.inventory)
            implementation(projects.feature.quotebuilder)
            implementation(projects.feature.preview)
            implementation(projects.feature.reports)
            implementation(projects.feature.profile)
            api(libs.koin.core)
            implementation(libs.navigation.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.lifecycle.runtime.compose)
        }
    }
}
