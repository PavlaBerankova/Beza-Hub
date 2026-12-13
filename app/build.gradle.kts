import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * The version comes from the release tag: `./gradlew assembleRelease -PappVersion=1.2.3` (the release workflow
 * passes the tag without its "v"). versionCode must grow with every release or Android refuses the update, so it is
 * derived from the version: 1.2.3 → 10203. Without the property it is a local build: 0.0.0-dev.
 */
val appVersion: String = (findProperty("appVersion") as String?)?.removePrefix("v") ?: "0.0.0-dev"
val appVersionCode: Int = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)").find(appVersion)?.destructured
    ?.let { (major, minor, patch) -> major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt() }
    ?.takeIf { it > 0 }
    ?: 1

/**
 * The release signing key. CI hands it over in environment variables (from GitHub secrets); on a Mac it may sit in
 * keystore.properties next to this file (git-ignored). Without either, the release build is left unsigned.
 */
val signing: Map<String, String?> = run {
    val file = rootProject.file("keystore.properties")
    val props = Properties().apply { if (file.exists()) file.inputStream().use(::load) }
    mapOf(
        "storeFile" to (System.getenv("BEZA_KEYSTORE_FILE") ?: props.getProperty("storeFile")),
        "storePassword" to (System.getenv("BEZA_KEYSTORE_PASSWORD") ?: props.getProperty("storePassword")),
        "keyAlias" to (System.getenv("BEZA_KEY_ALIAS") ?: props.getProperty("keyAlias")),
        "keyPassword" to (System.getenv("BEZA_KEY_PASSWORD") ?: props.getProperty("keyPassword"))
    )
}
val canSignRelease = signing.values.all { !it.isNullOrBlank() }

android {
    namespace = "com.berpod.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.berpod.app"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = file(signing.getValue("storeFile")!!)
                storePassword = signing["storePassword"]
                keyAlias = signing["keyAlias"]
                keyPassword = signing["keyPassword"]
            }
        }
    }

    buildTypes {
        release {
            if (canSignRelease) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time APIs newer than the phone (LocalDate.ofInstant is Android 14+) are bundled with the app.
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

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
    implementation(libs.reorderable)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.rssparser)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    implementation(libs.androidx.work.runtime)

    implementation(libs.youtube.player)

    testImplementation(libs.junit)
    // Android ships org.json; plain JVM unit tests need the real one.
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)
}
