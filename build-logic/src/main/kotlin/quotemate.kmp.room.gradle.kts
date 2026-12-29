/** Adds the Room database, its KSP compiler for every target, and schema export. */
plugins {
    id("quotemate.kmp.library")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

room {
    // One folder per target: a shared one fails whenever only some targets were rebuilt after a schema change.
    listOf("android", "iosArm64", "iosSimulatorArm64").forEach { target ->
        schemaDirectory(target, "$projectDir/schemas/$target")
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(catalog.lib("room-runtime"))
            implementation(catalog.lib("sqlite-bundled"))
        }
    }
}

dependencies {
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach { configuration ->
        add(configuration, catalog.lib("room-compiler"))
    }
}
