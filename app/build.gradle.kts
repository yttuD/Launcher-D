plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.launcherd"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.launcherd"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-l03a-r1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "channel"
    productFlavors {
        create("experimental") {
            dimension = "channel"
            applicationIdSuffix = ".experimental"
            versionNameSuffix = "-exp"
            buildConfigField("boolean", "IS_EXPERIMENTAL", "true")
            // Lab-only debug signing isolated strictly to experimental flavor
            signingConfig = signingConfigs.getByName("debug")
        }
        create("stable") {
            dimension = "channel"
            buildConfigField("boolean", "IS_EXPERIMENTAL", "false")
            // Stable MUST NEVER use debug signing; release keystore remains outside Git
            signingConfig = null
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        buildConfig = true
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

configurations.matching {
    it.name in setOf(
        "experimentalReleaseRuntimeClasspath",
        "experimentalDebugRuntimeClasspath",
        "stableReleaseRuntimeClasspath",
        "stableDebugRuntimeClasspath",
        "experimentalDebugUnitTestRuntimeClasspath",
        "stableDebugUnitTestRuntimeClasspath",
        "experimentalDebugAndroidTestRuntimeClasspath"
    )
}.configureEach {
    // Kotlin 2.0+ merges kotlin-stdlib-common into kotlin-stdlib; excluding the empty alias keeps AGP lockfile resolution deterministic.
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
    resolutionStrategy.activateDependencyLocking()
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.uiautomator)
}
