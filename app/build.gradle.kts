plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Room writes the database schema of every version here, so a migration can be checked against the real one
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.bobby.cadence"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bobby.cadence"
        minSdk = 26
        targetSdk = 35
        // CI passes these (-PappVersion / -PappCode); local builds fall back to 1.0
        versionCode = (project.findProperty("appCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("appVersion") as String?) ?: "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // the exported Room schemas are test assets, so a migration test can build the old database
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    // Release signing comes from the environment (GitHub Actions secrets, or your shell), never from the repo.
    // Without it - a fresh clone, a pull request, a fork - release builds are signed with the debug key,
    // so everyone can still build and install. See docs/RELEASING.md.
    val keystore = System.getenv("CADENCE_KEYSTORE")?.takeIf { it.isNotBlank() }
    signingConfigs {
        if (keystore != null && file(keystore).exists()) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("CADENCE_STORE_PASSWORD")
                keyAlias = System.getenv("CADENCE_KEY_ALIAS") ?: "cadence"
                keyPassword = System.getenv("CADENCE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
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
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    testOptions {
        // Robolectric needs the merged resources to start a fake Android in the unit tests
        unitTests.isIncludeAndroidResources = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.1")

    testImplementation("junit:junit:4.13.2")
    // the JVM has no org.json; Android supplies it at runtime
    testImplementation("org.json:json:20240303")
    // a fake Android on the JVM, so the repository can be tested against a real (in-memory) Room database
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")

    // migration tests that run on an emulator (see .github/workflows/migrations.yml)
    androidTestImplementation("androidx.room:room-testing:2.8.5")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
