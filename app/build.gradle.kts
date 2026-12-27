import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
val anahtar = System.getenv("MYG_KEYSTORE_FILE")?.let(::File)?.takeIf { it.exists() }
val surumNo = System.getenv("MYG_VERSION")?.toIntOrNull() ?: 1

android {
    namespace = "com.myg.poweranalyzer"
    compileSdk = 36
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = "com.myg.poweranalyzer"
        minSdk = 28
        targetSdk = 36
        versionCode = surumNo
        versionName = "1.0.$surumNo"
    }
    signingConfigs {
        if (anahtar != null) create("yayin") {
            storeFile = anahtar
            storePassword = System.getenv("MYG_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("MYG_KEY_ALIAS")
            keyPassword = System.getenv("MYG_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            // Anahtar yalnızca GitHub Actions'ta var; yerel derleme debug anahtarıyla imzalanır
            signingConfig = signingConfigs.getByName(if (anahtar != null) "yayin" else "debug")
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; aidl = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // android.jar içindeki org.json birim testte sahtedir
}
