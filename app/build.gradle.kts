plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val configuredReleaseCertSha256: String = (
    project.findProperty("EXPECTED_CERT_SHA256") as? String
        ?: System.getenv("EXPECTED_CERT_SHA256")
        ?: "PLACEHOLDER_CONFIGURE_RELEASE_SHA256"
    ).trim()

val shouldEnforceReleaseSignature: Boolean =
    configuredReleaseCertSha256.isNotEmpty() &&
        !configuredReleaseCertSha256.startsWith("PLACEHOLDER", ignoreCase = true)

android {
    namespace = "com.whatsauto.agent"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.whatsauto.agent"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "GITHUB_OWNER", "\"manueltutalcha-boop\"")
        buildConfigField("String", "GITHUB_REPO", "\"whatsauto-agent-android\"")
        buildConfigField("String", "EXPECTED_CERT_SHA256", "\"$configuredReleaseCertSha256\"")
        buildConfigField("boolean", "ENFORCE_SIGNATURE", "false")
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "ENFORCE_SIGNATURE", "false")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "ENFORCE_SIGNATURE", shouldEnforceReleaseSignature.toString())
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

ksp {
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
