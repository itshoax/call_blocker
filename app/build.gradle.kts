plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.hoaxlabs.prefixblocker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hoaxlabs.prefixblocker"
        minSdk = 29          // CallScreeningService role needs Android 10+
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
// No extra dependencies: uses only the Android framework + Kotlin stdlib.
