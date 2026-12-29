pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "QuoteMate"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":androidApp", ":shared")
include(":core:domain", ":core:data", ":core:document", ":core:designsystem")
include(
    ":feature:dashboard",
    ":feature:inventory",
    ":feature:quotebuilder",
    ":feature:preview",
    ":feature:reports",
    ":feature:profile",
)
