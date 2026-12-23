import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.alarmo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.alarmo"
        minSdk = 29
        targetSdk = 36
        // The build number is the commit count plus 21 (where numbering stood when the history
        // was restarted for the public repo). Both GitHub repos share this history, so the same
        // commit gets the same number in each, and every new build installs over the last.
        val buildNumber = providers.exec {
            commandLine("git", "rev-list", "--count", "HEAD")
            isIgnoreExitValue = true
        }.standardOutput.asText.get().trim().toIntOrNull()?.plus(21) ?: 1
        versionCode = buildNumber
        versionName = "build $buildNumber"
    }

    // Official builds are signed with one fixed key, so each new APK installs over the last
    // and keeps your alarms. The key is never committed: CI restores it from repository
    // secrets, and a local copy lives in app/alarmo.keystore with its password in
    // keystore.properties (both git-ignored). Without the key, builds fall back to the
    // debug key, which is fine for trying the code but can't update an official install.
    val keystoreFile = file("alarmo.keystore")
    val keystorePassword = System.getenv("ALARMO_KEYSTORE_PASSWORD")
        ?: rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
            Properties().apply { f.inputStream().use { load(it) } }.getProperty("password")
        }
    val hasOfficialKey = keystoreFile.exists() && keystorePassword != null
    signingConfigs {
        if (hasOfficialKey) {
            create("official") {
                storeFile = keystoreFile
                storePassword = keystorePassword
                keyAlias = "alarmo"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        debug {
            if (hasOfficialKey) signingConfig = signingConfigs.getByName("official")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (hasOfficialKey) "official" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    // Screenshot tests (Paparazzi) are opt-in: ./gradlew recordPaparazziDebug -Pscreenshots
    if (project.hasProperty("screenshots")) {
        sourceSets.getByName("test").java.srcDir("src/screenshotTest/java")
    }
}

if (project.hasProperty("screenshots")) {
    apply(plugin = "app.cash.paparazzi")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    testImplementation("junit:junit:4.13.2")
}
