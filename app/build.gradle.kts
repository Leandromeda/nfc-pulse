import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val signingProps = Properties().apply {
    val envStoreFile = System.getenv("KEYSTORE_FILE")
    val localFile = rootProject.file("keystore.properties")
    val homeFile = file("${System.getProperty("user.home")}/.nfc-pulse-keystore/signing.properties")
    when {
        !envStoreFile.isNullOrBlank() -> {
            setProperty("storeFile", envStoreFile)
            setProperty("storePassword", System.getenv("KEYSTORE_PASSWORD") ?: "")
            setProperty("keyAlias", System.getenv("KEY_ALIAS") ?: "")
            setProperty("keyPassword", System.getenv("KEY_PASSWORD") ?: "")
        }
        localFile.exists() -> FileInputStream(localFile).use { load(it) }
        homeFile.exists() -> FileInputStream(homeFile).use { load(it) }
    }
}

android {
    namespace = "io.github.leandromeda.nfcpulse"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.leandromeda.nfcpulse"
        minSdk = 26
        targetSdk = 35
        versionCode = 12000
        versionName = "1.20.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "GITHUB_OWNER", "\"Leandromeda\"")
        buildConfigField("String", "GITHUB_REPO", "\"nfc-pulse\"")
        buildConfigField("String", "GITHUB_PROFILE_URL", "\"https://github.com/Leandromeda\"")
        buildConfigField("String", "WEBSITE_URL", "\"https://leandromeda.github.io/nfc-pulse/\"")
    }

    signingConfigs {
        create("release") {
            val sf = signingProps.getProperty("storeFile")
            if (!sf.isNullOrBlank() && file(sf).exists()) {
                storeFile = file(sf)
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning?.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
