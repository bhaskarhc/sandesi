// :app is the Android application module. It depends on :domain for business logic.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose) // Compose compiler plugin (ships with Kotlin 2.x)
    alias(libs.plugins.kotlin.serialization) // JSON support for the Gmail API models
    alias(libs.plugins.ksp)            // code generator used by Room and Hilt
    alias(libs.plugins.hilt)           // dependency injection
}

android {
    namespace = "com.bhc.sandesi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bhc.sandesi"
        minSdk = 29 // Android 10: first version with RoleManager for the default-SMS role
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "com.bhc.sandesi.HiltTestRunner"

        // HTTPS URL of a hosted rules JSON (see docs/PLAY-COMPLIANCE.md). Empty = remote updates off.
        buildConfigField("String", "RULES_URL", "\"\"")
    }

    // Release signing is read from Gradle properties (e.g. ~/.gradle/gradle.properties), never from the repo.
    // See README "Build an APK". Without them the release build is simply unsigned.
    val releaseKeystore = providers.gradleProperty("SANDESI_KEYSTORE").orNull
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.gradleProperty("SANDESI_KEYSTORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("SANDESI_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("SANDESI_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true // generates BuildConfig (DEBUG flag, RULES_URL)
    }

    testOptions {
        // The MMS library logs through android.util.Log; in JVM unit tests those calls just return defaults.
        unitTests.isReturnDefaultValues = true
    }
}

// Room writes its schema as JSON here on every build. Commit these files: they let us
// write and test database migrations when the schema changes in future releases.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.icons.extended) // rounded icon set; R8 strips the unused ones in release
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.glance.appwidget) // Compose-style home-screen widgets

    implementation(libs.retrofit)                       // HTTP client for the Gmail REST API
    implementation(libs.retrofit.kotlinx.serialization) // JSON <-> Kotlin classes
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.auth)             // Google sign-in / OAuth consent for Gmail
    implementation(libs.kotlinx.coroutines.play.services) // `await()` for Google Play Services tasks

    // Open-source MMS PDU parser (Apache-2.0). We use only its parser/persister classes, so its old
    // transitive HTTP stack is excluded; see proguard-rules.pro for the matching -dontwarn.
    implementation(libs.smsmms) { isTransitive = false }

    implementation(libs.play.billing)                   // Google Play Billing (Pro upgrade)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.sqlcipher.android)       // encrypts the Room database file
    implementation(libs.androidx.sqlite)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.work.runtime)   // background jobs (SMS processing, Gmail sync)
    implementation(libs.androidx.hilt.work)      // lets Hilt inject dependencies into workers
    ksp(libs.androidx.hilt.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    // Compose tests use Espresso to wait for idle; versions before 3.6 crash on the newest Android releases.
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4) // Compose UI testing (finders, assertions, clicks)
    debugImplementation(libs.androidx.compose.ui.test.manifest)      // empty test Activity for isolated component tests
    androidTestImplementation(libs.hilt.android.testing)             // swap real modules for fakes in tests
    kspAndroidTest(libs.hilt.compiler)
}
