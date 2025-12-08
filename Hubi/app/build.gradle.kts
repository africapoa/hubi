plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.africapoa.hubi"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.africapoa.hubi"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        val apiUrl = project.findProperty("API_URL") as String? ?: "https://hubi.africapoa.com"
        buildConfigField("String", "API_URL", "\"${apiUrl}\"")
        val maptilerKey = project.findProperty("MAPTILER_API_KEY") as String? ?: ""
        buildConfigField("String", "MAPTILER_API_KEY", "\"${maptilerKey}\"")
        val orsKey = project.findProperty("ORS_API_KEY") as String? ?: ""
        buildConfigField("String", "ORS_API_KEY", "\"${orsKey}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/INDEX.LIST"
            pickFirsts += "mozilla/public-suffix-list.txt"
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.benchmark.macro)
  implementation(libs.firebase.crashlytics.buildtools)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  implementation(libs.googleid)
  implementation(libs.kotlin.reflect)
  testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.ui)
    implementation(libs.material3)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.com.africapoa.fn)
    implementation(libs.androidx.material.icons.extended)

  implementation (libs.play.services.auth)
  implementation (libs.play.services.auth.api.phone)
  implementation (libs.google.auth.library.oauth2.http)
  implementation (libs.gson)
  implementation(libs.google.api.services.sheets )
  implementation(libs.google.cloud.storage)
  implementation(enforcedPlatform(libs.libraries.bom))
  implementation (libs.api.client.google.api.client.android)
  implementation (libs.google.api.services.calendar)
  implementation(libs.coil.compose)
  implementation(libs.maplibre.android)

  // Image cropping
  implementation("com.vanniktech:android-image-cropper:4.5.0")

  // WebSocket support
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation(libs.play.services.location)
  implementation(libs.androidx.datastore.preferences)


// For Compose Material (v1.x)
    implementation ( libs.androidx.material )

// or for Compose Material3 (preferred going forward)
    implementation (libs.androidx.animation)




}
