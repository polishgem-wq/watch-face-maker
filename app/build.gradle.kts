plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.tjsmoapp.watchfacemaker"
    compileSdk = 36

    defaultConfig {
        // Phone and watch apps share one applicationId so the Wear Data Layer connects them.
        applicationId = "com.tjsmoapp.watchfacemaker"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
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

    packaging {
        resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/DEPENDENCIES")
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.apksig)
    implementation(libs.bcpkix)
    implementation(libs.validator.push.android) {
        exclude(group = "com.google.guava", module = "listenablefuture")
    }

    testImplementation(libs.junit)
}

// Guava already contains ListenableFuture; the stand-alone artifact would duplicate it.
configurations.configureEach {
    exclude(group = "com.google.guava", module = "listenablefuture")
}
