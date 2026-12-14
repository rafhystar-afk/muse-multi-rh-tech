import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use(::load)
    }
}

android {
    namespace = "id.rhtech.musemulti"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.rhtech.musemulti"
        minSdk = 26
        targetSdk = 34
        versionCode = 40011
        versionName = "4.0.8"
    }

    signingConfigs {
        // CI: keystore debug stabil dari GitHub Actions secrets
        // (DEBUG_KEYSTORE_PATH / DEBUG_KEYSTORE_PASSWORD / DEBUG_KEY_ALIAS /
        // DEBUG_KEY_PASSWORD), sama seperti alpha.14-22 dan v3.0.0-alpha.1-5.
        // Tanpa env, debug memakai keystore debug bawaan AGP.
        val debugKeystorePath = System.getenv("DEBUG_KEYSTORE_PATH")
        if (!debugKeystorePath.isNullOrBlank()) {
            getByName("debug") {
                storeFile = file(debugKeystorePath)
                storePassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("DEBUG_KEY_ALIAS")
                keyPassword = System.getenv("DEBUG_KEY_PASSWORD")
            }
        }
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    // v4.0.2: pemeriksaan berkala notifikasi Ruang Kerja saat aplikasi
    // tertutup (WorkManager, minimum 15 menit).
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    // Google Identity Services: AuthorizationClient untuk izin Drive (alpha.15)
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    // v4.0.8: VPN WireGuard dalam aplikasi (GoBackend), hanya
    // trafik aplikasi ini lewat IncludedApplications.
    implementation("com.wireguard.android:tunnel:1.0.20230706")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.animation:animation-core")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    testImplementation("junit:junit:4.13.2")
    // org.json asli untuk unit test JVM: android.jar hanya berisi stub
    // org.json yang melempar RuntimeException("Stub!") — tanpa ini,
    // DownloadHistoryTest (round-trip JSON) selalu gagal di CI.
    testImplementation("org.json:json:20240303")
}
