plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.reechaardoom.gigleft"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.reechaardoom.gigleft"
        minSdk = 30
        targetSdk = 34
        versionCode = 3
        versionName = "1.1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Keine externen Bibliotheken nötig – nur Android-Bordmittel.
