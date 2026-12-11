plugins {
    id("com.android.application")
}

android {
    namespace = "com.hon2838.notifvolume"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hon2838.notifvolume"
        minSdk = 30
        targetSdk = 34
        versionCode = 3
        versionName = "1.1.1"
    }

    val localDebugKeystore = rootProject.file("debug.keystore")
    if (localDebugKeystore.exists()) {
        signingConfigs {
            getByName("debug") {
                storeFile = localDebugKeystore
                storePassword = "android"
                keyAlias = "notifvolume"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.wear.tiles:tiles:1.4.1")
    implementation("androidx.wear.protolayout:protolayout:1.2.1")
    implementation("com.google.guava:guava:33.3.1-android")
}
