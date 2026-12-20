import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Egyedi build-azonosító (rövid hash), ami minden fordításnál frissül
val buildHash: String = "%08x".format(System.currentTimeMillis().hashCode())

// Release aláírás a keystore.properties alapján (nincs verziókövetve). Ha hiányzik,
// a projekt továbbra is lefordul – a release build ilyenkor aláíratlan marad.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
val hasReleaseKeystore = keystorePropsFile.exists()

android {
    namespace = "com.example.ipcamapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ipcamapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BUILD_HASH", "\"$buildHash\"")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: zsugorítás + obfuszkálás + nem használt erőforrások kidobása.
            // Keep szabályok: src/main/keepRules/rules.keep. Release buildet mindig próbáld ki!
            optimization {
                enable = true
            }
            isShrinkResources = true
            if (hasReleaseKeystore) signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.rtsp)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.recyclerview)
    // QR-kód generálás és beolvasás (kamera megosztás két telefon között)
    implementation(libs.zxing.android.embedded)
    testImplementation(libs.junit)
    // valódi org.json a unit tesztekhez (az android.jar stubja helyett)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}