plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

version = "2025.7.0"

android {
    namespace = "com.mylopaws"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mylopaws"
        minSdk = 24
        targetSdk = 35
        versionCode = 8
        versionName = "8.0.0"
        manifestPlaceholders["auth0Domain"] = "dev-goyhh11axb3e3l7w.us.auth0.com"
        manifestPlaceholders["auth0Scheme"] = "mylopaws"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BUY_SDK_VERSION", "\"${project.version}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
}

dependencies {
    // Auth0 SDK
    implementation("com.auth0.android:auth0:3.10.0")
    //Elevenlabs Agents SDK (Android)
    implementation ("io.elevenlabs:elevenlabs-android:0.5.3")
    implementation(libs.androidx.core.ktx)
    implementation ("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("com.google.android.libraries.places:places:3.5.0")
    implementation("com.auth0.android:jwtdecode:2.0.1")
    implementation("com.squareup.okhttp3:okhttp:4.10.0")
    implementation("org.json:json:20231013")
    // Coroutines for async operations
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("com.razorpay:checkout:1.6.33")
    implementation("com.guardsquare:proguard-annotations:7.8.2")
    // ML Kit Text Recognition for OCR
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // PDF Renderer for PDF support
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
}