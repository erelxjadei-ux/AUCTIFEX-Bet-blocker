plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ng.betblocker"
    compileSdk = 34

    defaultConfig {
        applicationId = "ng.betblocker"
        minSdk = 26
        targetSdk = 34
        versionCode = 29
        versionName = "29"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Optional private release key; the public legacy debug key is used
        // for CI debug builds so they remain compatible with the old APK line.
        val privateKeyPath = System.getenv("RELEASE_KEYSTORE")
        if (privateKeyPath != null && file(privateKeyPath).exists()) {
            create("release") {
                storeFile = file(privateKeyPath)
                storePassword = System.getenv("RELEASE_PASSWORD")
                keyAlias = "auctifex"
                keyPassword = System.getenv("RELEASE_PASSWORD")
            }
        }
    }

    val releaseSigning = signingConfigs.findByName("release")

    buildTypes {
        release {
            isMinifyEnabled = false
            if (releaseSigning != null) signingConfig = releaseSigning
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}