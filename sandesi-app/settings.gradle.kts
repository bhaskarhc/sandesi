// Entry point of the Gradle build: declares where plugins/libraries come from
// and which modules (sub-projects) exist.
pluginManagement {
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

rootProject.name = "sandesi"

// :app    = the Android application (UI, receivers, workers, database)
// :domain = pure Kotlin business logic (parser, matcher) with NO Android imports,
//           so it can be unit-tested fast on the JVM.
include(":app", ":domain")
