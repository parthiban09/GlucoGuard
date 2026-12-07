plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.glucoguard.mobile"
    compileSdk = 37

    defaultConfig {
        // Must be the SAME applicationId as the watch app, or the Data Layer won't connect them.
        applicationId = "com.glucoguard"
        minSdk = 30 // Android 11+: needed for strong biometric + PIN unlock
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    buildTypes {
        debug {
            // SHA-256 of the Android Studio debug certificate on this Mac.
            buildConfigField("String", "SIGNING_CERT_SHA256", "\"831c38e1637799e7254176638e7803c803bdbf14a81e52840547b6ff94a438ac\"")
        }
        release {
            // Anti-repackaging: put your release certificate's SHA-256 in gradle.properties
            // (glucoguard.releaseCertSha256=...). Any re-signed copy will then refuse to show data.
            val cert = (project.findProperty("glucoguard.releaseCertSha256") as String?).orEmpty().replace(":", "")
            buildConfigField("String", "SIGNING_CERT_SHA256", "\"$cert\"")
            // R8: shrinks, optimises and obfuscates the code, and strips debug logs.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation("androidx.biometric:biometric:1.1.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
}
