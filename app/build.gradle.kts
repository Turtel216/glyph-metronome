import java.net.URI
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.glyphmetronome"
    compileSdk {
        version =
            release(
                libs.versions.compileSdk
                    .get()
                    .toInt(),
            ) {
                minorApiLevel =
                    libs.versions.compileSdkMinor
                        .get()
                        .toInt()
            }
    }

    defaultConfig {
        applicationId = "com.glyphmetronome"
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        // One key for every machine, so each build can replace the last one on the phone.
        getByName("debug") {
            storeFile = rootProject.file("keystore/debug.keystore")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }


    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions.unitTests.isIncludeAndroidResources = true
}

/** Downloads the Glyph SDK.*/
abstract class DownloadGlyphSdk : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputFile
    abstract val file: RegularFileProperty

    @TaskAction
    fun download() {
        val target = file.get().asFile
        // A copy that was put there by hand is fine too, as long as it is the same file.
        if (target.exists() && target.readBytes().sha256() == sha256.get()) return

        val bytes = URI(url.get()).toURL().openStream().use { it.readBytes() }
        val actual = bytes.sha256()
        check(actual == sha256.get()) { "The Glyph SDK has checksum $actual instead of ${sha256.get()}" }
        target.writeBytes(bytes)
    }

    private fun ByteArray.sha256(): String =
        MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }
}

val downloadGlyphSdk = tasks.register<DownloadGlyphSdk>("downloadGlyphSdk") {
    val name = "glyph-matrix-sdk-${libs.versions.glyphSdk.get()}.aar"
    // A fixed commit, so the file cannot change. Update it and the checksum together with the version.
    val commit = "8ee807a9312a640b0d43051450924e3446bc1d78"
    url = "https://raw.githubusercontent.com/Nothing-Developer-Programme/Glyph-Developer-Kit/$commit/sdk/$name"
    sha256 = "329393019db5f0f987c6245855d13fa273d06756c68829ca0f6ae686ba336da1"
    file = layout.projectDirectory.file("libs/$name")
}

dependencies {
    implementation(project(":core"))
    implementation(files(downloadGlyphSdk.flatMap { it.file }))
    implementation(libs.androidx.datastore.preferences)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

}
