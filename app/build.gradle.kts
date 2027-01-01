plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "aio.kiosk.demo"
    compileSdk = 35

    defaultConfig {
        applicationId = "aio.kiosk.demo"
        minSdk = 26 // variable-font axes
        targetSdk = 35
        versionCode = 5
        versionName = "2.2.1"
    }

    // One key for every build, so a new APK installs over the old one.
    // The keystore is not in the repo; see README.
    signingConfigs {
        create("demo") {
            storeFile = rootProject.file(System.getenv("KEYSTORE") ?: "demo.keystore")
            storePassword = System.getenv("KEYSTORE_PASS") ?: "android"
            keyAlias = "demo"
            keyPassword = System.getenv("KEYSTORE_PASS") ?: "android"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("demo")
        }
        debug { signingConfig = signingConfigs.getByName("demo") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
