plugins {
    id("com.android.application") version "8.7.3" apply false
    kotlin("android") version "2.0.21" apply false
}

android {
    namespace = "com.contagious.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.contagious.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.1.2"
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("SIGNING_STORE_FILE")
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val keystorePath = System.getenv("SIGNING_STORE_FILE")
            if (!keystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}
