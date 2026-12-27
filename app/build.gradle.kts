plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.screenshot)
}

import java.util.Properties

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}
val mapsApiKey = System.getenv("MAPS_API_KEY") 
    ?: localProperties.getProperty("MAPS_API_KEY") 
    ?: "DEMO_KEY"

android {
    experimentalProperties["android.experimental.enableScreenshotTest"] = true
    namespace = "com.example.vibefinance"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.ricky688.vibefinance"
        minSdk = 24
        targetSdk = 36
        versionCode = 282
        versionName = "1.6.69"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        manifestPlaceholders["githubDistribution"] = false
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            isDefault = true
            manifestPlaceholders["githubDistribution"] = true
        }
        create("play") {
            dimension = "distribution"
            manifestPlaceholders["githubDistribution"] = false
        }
    }

    androidResources {
        localeFilters += listOf("en", "zh-rHK", "zh-rTW", "zh", "b+zh+Hant")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/release.keystore")
            storePassword = "vibefinance123"
            keyAlias = "vibefinance"
            keyPassword = "vibefinance123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
      compose = true
      aidl = false
      buildConfig = false
      shaders = false
    }

    packaging {
      resources {
        excludes += "/META-INF/{AL2.0,LGPL2.1}"
      }
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
            all {
                val testTask = this as? org.gradle.api.tasks.testing.Test
                testTask?.jvmArgs("-XX:+EnableDynamicAgentLoading")
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":wear-contract"))
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation("androidx.compose.material3.adaptive:adaptive-navigation3:1.3.0-alpha05")
  implementation("androidx.compose.material3:material3-window-size-class")
  implementation(libs.androidx.compose.material3.navigation.suite)
  implementation("com.google.android.material:material:1.10.0") // Material color utilities for seed palettes
  implementation("dev.chrisbanes.haze:haze:1.7.2")
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  screenshotTestImplementation(libs.screenshot.validation.api)
  screenshotTestImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation("org.mockito:mockito-core:5.11.0")
  testImplementation("org.mockito.kotlin:mockito-kotlin:5.2.1")
  testImplementation("org.robolectric:robolectric:4.12.1")

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.rules)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Material Icons Extended
  implementation("androidx.compose.material:material-icons-extended")

  // Jetpack Compose A2UI
  implementation(libs.androidx.a2ui.model)
  implementation(libs.androidx.a2ui.engine)
  implementation(libs.androidx.a2ui.compose.runtime)
  implementation(libs.androidx.a2ui.compose.ui)
  implementation(libs.androidx.compose.material3.a2ui)

  // Room
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)

  // Hilt
  implementation(libs.hilt.android)

  // WorkManager
  implementation("androidx.work:work-runtime-ktx:2.9.0")

  // Coil Image Loading
  implementation("io.coil-kt:coil-compose:2.7.0")

  // Google Maps SDK & Compose
  implementation("com.google.android.gms:play-services-maps:19.0.0")
  implementation("com.google.android.gms:play-services-auth:21.3.0")
  implementation("com.google.maps.android:maps-compose:4.4.1")

  // OpenStreetMap (OSM)
  implementation("org.maplibre.gl:android-sdk:13.7.1")

  // On-device Receipt OCR (ML Kit Chinese + Latin bundled) & EXIF rotation
  implementation("com.google.mlkit:text-recognition-chinese:16.0.1")
  implementation("androidx.exifinterface:exifinterface:1.4.2")
}
