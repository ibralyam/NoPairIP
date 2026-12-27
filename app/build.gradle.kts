plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.ibralyam.nopairip"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.github.ibralyam.nopairip"
        minSdk = 30
        targetSdk = 33
        versionCode = 1
        versionName = "v1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    val ksFile = System.getenv("KEYSTORE_FILE")?.let { rootProject.file(it) }
    val ksExists = ksFile != null && ksFile.exists()

    signingConfigs {
        if (ksExists) {
            create("release") {
                storeFile = ksFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            if (ksExists) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
}
