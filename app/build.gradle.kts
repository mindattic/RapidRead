import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.mindattic.rapidread"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mindattic.rapidread"
        // minSdk 24 (Android 7.0): Google Play refuses bundles below 24 (Play automatic protection).
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    // Release signing (RR-T21). Values come from a gitignored keystore.properties at the repo root
    // (storeFile, storePassword, keyAlias, keyPassword) or from RAPIDREAD_KEYSTORE_PATH /
    // RAPIDREAD_STORE_PASSWORD / RAPIDREAD_KEY_ALIAS / RAPIDREAD_KEY_PASSWORD. With neither, the
    // release build is left unsigned so debug and CI builds still work.
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun signingValue(prop: String, env: String): String? =
        keystoreProps.getProperty(prop)?.takeIf { it.isNotBlank() }
            ?: System.getenv(env)?.takeIf { it.isNotBlank() }
    val storePath = signingValue("storeFile", "RAPIDREAD_KEYSTORE_PATH")
    val storePass = signingValue("storePassword", "RAPIDREAD_STORE_PASSWORD")
    val keyAliasValue = signingValue("keyAlias", "RAPIDREAD_KEY_ALIAS")
    val keyPass = signingValue("keyPassword", "RAPIDREAD_KEY_PASSWORD")
    val hasSigning = storePath != null && storePass != null && keyAliasValue != null && keyPass != null

    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = rootProject.file(storePath!!)
                storePassword = storePass
                keyAlias = keyAliasValue
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    // Cloud provider client IDs (RR-T31+): never committed. Each is blank by default, which the
    // CloudProvider implementations read as "not configured" and show accordingly instead of
    // attempting a sign-in that can only fail. Fill in cloud.properties (see cloud.properties.example)
    // once you've registered an app with the provider, or set the matching environment variable.
    val cloudProps = Properties().apply {
        val f = rootProject.file("cloud.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun cloudValue(prop: String, env: String): String =
        cloudProps.getProperty(prop)?.takeIf { it.isNotBlank() }
            ?: System.getenv(env)?.takeIf { it.isNotBlank() }
            ?: ""
    defaultConfig {
        buildConfigField("String", "GOOGLE_DRIVE_CLIENT_ID", "\"${cloudValue("googleDriveClientId", "RAPIDREAD_GOOGLE_DRIVE_CLIENT_ID")}\"")
        buildConfigField("String", "ONEDRIVE_CLIENT_ID", "\"${cloudValue("oneDriveClientId", "RAPIDREAD_ONEDRIVE_CLIENT_ID")}\"")
        buildConfigField("String", "DROPBOX_APP_KEY", "\"${cloudValue("dropboxAppKey", "RAPIDREAD_DROPBOX_APP_KEY")}\"")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    // Foldable/multi-window awareness, so the reader adapts to a hinge or unfolded tablet-sized
    // window instead of just stretching a phone layout (matches TrekUI's androidx.window usage).
    implementation(libs.androidx.window)
    // PDF text extraction for file import (RR-T11); Apache PDFBox ported to run on Android.
    implementation(libs.pdfbox.android)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
