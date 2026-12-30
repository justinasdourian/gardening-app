plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// The Firebase configs stay out of the public repo. A build without them works, with no accounts.
googleServices {
    missingGoogleServicesStrategy =
        com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.WARN
}

// The release workflow passes -PappVersion=X.Y.Z. versionCode follows from it, so a later release always
// installs over an earlier one. Minor and patch stay under 100.
val appVersion = providers.gradleProperty("appVersion").getOrElse("0.1.0")
val (major, minor, patch) = appVersion.split(".").map(String::toInt)

// Only the release workflow has the release key. Without it, release builds come out unsigned.
val releaseKeystore: String? = System.getenv("RELEASE_KEYSTORE_FILE")

// A release signed without Firebase's config would quietly drop accounts and stop saving for everyone.
check(releaseKeystore == null || file("src/release/google-services.json").exists()) {
    "A release needs app/src/release/google-services.json"
}

android {
    namespace = "com.gardeningapp"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.garden_planner"
        minSdk = 26
        targetSdk = 36
        versionCode = major * 10_000 + minor * 100 + patch
        versionName = appVersion
    }

    signingConfigs {
        // One debug key for everyone, so a CI-built APK installs over an Android Studio build and back.
        // It is public on purpose: it only signs debug builds.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = "garden-patch"
                // A PKCS12 keystore has one password for the store and its keys.
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        // A second app on the phone, so testing never touches the garden in the release app.
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            // Phones only. ML Kit's text reader is about 11 MB for each processor type.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // The shared module's test helpers, for the tests still here.
    sourceSets.getByName("test").kotlin.directories.addAll(
        listOf("../shared/src/testHelpers/common/kotlin", "../shared/src/testHelpers/android/kotlin"),
    )

    testOptions {
        // Robolectric needs merged resources so Compose UI tests can resolve strings.
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        lintConfig = file("lint.xml")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.compose.multiplatform.resources)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.kotlinx.datetime)
    implementation(libs.ktor.client.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.room.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
