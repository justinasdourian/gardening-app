import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Code both phones share. It has no build types (AGP 9 doesn't allow them), so debug-only code stays in the shells.
kotlin {
    android {
        namespace = "com.gardeningapp.shared"
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 26
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        // Both are off by default in this plugin, and shared text, fonts and tests need them.
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    compilerOptions {
        allWarningsAsErrors = true
        // Room needs an expect object for the database constructor, which Kotlin still calls beta.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.ui)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.compose.multiplatform.resources)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            // Each app passes in its phone's engine.
            api(libs.ktor.client.core)
            // The scan screen in app/ uses these too.
            api(libs.lifecycle.runtime.compose)
            api(libs.lifecycle.viewmodel.compose)
            api(libs.navigationevent.compose)
        }
        // The status bar icons are set through it.
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
        }
        // Only the iPhone uses the bundled SQLite, so the Android APK doesn't carry it.
        iosMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.ktor.client.darwin)
        }
        // Helpers that the app's tests compile too.
        commonTest {
            kotlin.srcDir("src/testHelpers/common/kotlin")
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.ktor.client.mock)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.kotlinx.serialization.json)
            }
        }
        getByName("androidHostTest").kotlin.srcDir("src/testHelpers/android/kotlin")
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            // For the timing client's test against a real socket.
            implementation(libs.ktor.client.android)
            implementation(libs.kotlin.test.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.ui.test.junit4)
            // Its ComponentActivity is what gives the screens their back gesture.
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.compose.ui.test.manifest)
        }
    }
}

// The iPhone's tests read the shared test files straight from the repo, which the simulator can see.
tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest>().configureEach {
    // Without this a failure on GitHub's Mac shows no message.
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    environment(
        "SIMCTL_CHILD_TEST_RESOURCES",
        layout.projectDirectory.dir("src/commonTest/resources").asFile.path,
        false,
    )
}

room {
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    packageOfResClass = "com.gardeningapp.shared.resources"
    // The screens in app/ read this text and these fonts until they move here.
    publicResClass = true
}

dependencies {
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach {
        add(it, libs.androidx.room.compiler)
    }
}
