// :domain is a plain Kotlin/JVM module (not Android). Keeping business rules here
// means they can never accidentally depend on Android classes and run tests in milliseconds.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization) // generates JSON readers for the rule files
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(libs.kotlinx.coroutines.core) // api: Flow appears in this module's public interfaces
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
