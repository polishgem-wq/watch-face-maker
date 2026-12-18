plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.tjsmoapp.watchfacemaker.wear"
    compileSdk = 36

    defaultConfig {
        // Must match the phone app's applicationId so the Wear Data Layer connects them.
        applicationId = "com.tjsmoapp.watchfacemaker"
        // Watch Face Push needs Wear OS 6 (API 36), i.e. One UI 8 Watch on the Galaxy Watch5.
        minSdk = 36
        targetSdk = 36
        // Separate version space from the phone app.
        versionCode = 60000001
        versionName = "0.1.0"
    }

    signingConfigs {
        create("shared") {
            storeFile = rootProject.file("signing/app.keystore")
            storePassword = "watchfacemaker"
            keyAlias = "watchfacemaker"
            keyPassword = "watchfacemaker"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.wear.compose.foundation)
    implementation(libs.wear.compose.material3)
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.watchface.push)
}
