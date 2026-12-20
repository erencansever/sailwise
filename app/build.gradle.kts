val defaultApiBaseUrl = "https://erencansever.github.io/sailwise/v1/"

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "dev.erencansever.sailwise"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "dev.erencansever.sailwise"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"$defaultApiBaseUrl\"")
    }

    buildTypes {
        debug {
            // Debug builds can use a local copy of the mock API, e.g. from the emulator:
            //   python3 -m http.server 8000 --directory mock-api
            //   ./gradlew installDebug -Psailwise.apiBaseUrl=http://10.0.2.2:8000/v1/
            val apiBaseUrl = providers.gradleProperty("sailwise.apiBaseUrl").getOrElse(defaultApiBaseUrl)
            buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

room {
    // Exported schemas are committed, so every database version can be reviewed and migration-tested.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // One coroutines version everywhere. Without the BOM, the app got 1.9 through AndroidX while the
    // tests used 1.11, and instrumented tests crashed with NoSuchMethodError (see docs/ai-playbook.md #12).
    val coroutinesBom = platform(libs.kotlinx.coroutines.bom)
    implementation(coroutinesBom)
    testImplementation(coroutinesBom)
    androidTestImplementation(coroutinesBom)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    debugImplementation(libs.okhttp.logging)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.zxing.core)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Hilt 2.61 bundles kotlin-metadata-jvm 2.4, which cannot read Kotlin 2.5 class metadata.
    // Pin the matching version until Hilt ships with it. See docs/ai-playbook.md (#2).
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.okhttp.mockwebserver)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
