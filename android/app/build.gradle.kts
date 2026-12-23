plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

import java.io.FileInputStream
import java.util.Properties

val screenshotDir: String = providers.environmentVariable("PONY_SCREENSHOTS").orNull
    ?: layout.buildDirectory.dir("outputs/roborazzi").get().asFile.absolutePath

// Release signing lives outside the repo. -PponyReleaseProps=<file> overrides the default.
// Missing file → assembleRelease stays unsigned (no signingConfig).
val releasePropsFile: File = providers.gradleProperty("ponyReleaseProps").orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?.let { file(it) }
    ?: File(System.getProperty("user.home"), ".pony-release/keystore.properties")

val releaseKeystore: Properties? = releasePropsFile.takeIf { it.isFile }?.let { propsFile ->
    Properties().apply {
        FileInputStream(propsFile).use { load(it) }
    }
}

fun Properties.releaseKey(name: String): String {
    val value = getProperty(name)?.trim().orEmpty()
    if (value.isEmpty()) {
        error("$releasePropsFile is missing '$name' (expected storeFile, storePassword, keyAlias, keyPassword)")
    }
    return value
}


android {
    namespace = "app.pony.companion"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.pony.companion.dtr"
        minSdk = 29
        targetSdk = 36
        versionCode = 14
        versionName = "0.6.5-dtr.2"
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (releaseKeystore != null) {
        signingConfigs {
            create("release") {
                val storePath = releaseKeystore.releaseKey("storeFile")
                val store = File(storePath)
                storeFile = if (store.isAbsolute) store else File(releasePropsFile.parentFile, storePath)
                storePassword = releaseKeystore.releaseKey("storePassword")
                keyAlias = releaseKeystore.releaseKey("keyAlias")
                keyPassword = releaseKeystore.releaseKey("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (releaseKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        aidl = true
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.record", "true")
                it.systemProperty("roborazzi.output.dir", screenshotDir)
            }
        }
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.crypto.tink:tink-android:1.16.0")

    val camerax = "1.4.1"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.alphacephei:vosk-android:0.3.75")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("androidx.compose.foundation:foundation")

    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.46.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.46.1")
}
