plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.launcherd.l01.views"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.launcherd.l01.views"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-l01-views"
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            // Non-production R8-optimized build for L01 G20 benchmark only
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
