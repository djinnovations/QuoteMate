plugins {
    id("quotemate.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.document)
        }
    }
}
