import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.notchess"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.nambininasafidison.notchess"
        minSdk = 26
        targetSdk = 35
        // Each CI build gets a higher version code: Android and the Play Store refuse to go back.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 1
        versionName = "2.5.0"
        // An old version, for the emulator to update (see tools/ci-update.sh); never published.
        System.getenv("NOTCHESS_TEST_VERSION")?.takeIf { it.isNotBlank() }?.let {
            versionCode = 1
            versionName = it
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Where the app comes from: GitHub's releases, which it updates itself from, or the
    // Play Store, which updates it (and forbids the app to do so).
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            isDefault = true
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        create("play") {
            buildConfigField("boolean", "SELF_UPDATE", "false")
        }
    }

    // The app's private key, given by CI from the repository's secrets (see
    // docs/SIGNATURE.md). Without it, release builds use the debug key and CI does
    // not publish them.
    val uploadKeystore = System.getenv("NOTCHESS_KEYSTORE")?.takeIf { it.isNotBlank() }?.let { file(it) }?.takeIf { it.exists() }

    signingConfigs {
        // Debug key kept in the repository, so public: for tests only. It signed the
        // releases up to 2.2.0; tools/sign-apk.sh proves the passage to the private key.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (uploadKeystore != null) {
            create("upload") {
                storeFile = uploadKeystore
                storePassword = System.getenv("NOTCHESS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NOTCHESS_KEY_ALIAS")
                keyPassword = System.getenv("NOTCHESS_KEY_PASSWORD")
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
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (uploadKeystore != null) "upload" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        jniLibs {
            // Stockfish is an executable launched from nativeLibraryDir:
            // it must be extracted to disk at install time.
            useLegacyPackaging = true
            // Already stripped by tools/build-stockfish.sh.
            keepDebugSymbols += "**/libstockfish.so"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
