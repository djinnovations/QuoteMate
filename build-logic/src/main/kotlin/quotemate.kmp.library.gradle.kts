import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** Android + iOS library with the test setup every module shares. */
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    android {
        namespace = moduleNamespace
        compileSdk = catalog.int("androidCompileSdk")
        minSdk = catalog.int("androidMinSdk")
        withHostTest {}
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.add("kotlin.time.ExperimentalTime")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(catalog.lib("kotlinx-coroutines-core"))
            implementation(catalog.lib("koin-core"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(catalog.lib("kotlinx-coroutines-test"))
        }
    }
}
