plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val signingStorePath = System.getenv("JARVIS_KEYSTORE_PATH")
val signingStorePassword = System.getenv("JARVIS_KEYSTORE_PASSWORD")
val signingKeyAlias = System.getenv("JARVIS_KEY_ALIAS")
val signingKeyPassword = System.getenv("JARVIS_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    signingStorePath, signingStorePassword, signingKeyAlias, signingKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.jarvis.assistant"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jarvis.assistant"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "1.0.1-phone"
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("jarvis") {
                storeFile = file(signingStorePath!!)
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
                storeType = "JKS"
            }
        }
    }

    buildTypes {
        debug {
            // Use Android's standard debug keystore when CI signing secrets are absent.
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("jarvis")
        }
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("jarvis")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.graphics:graphics-shapes:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.github.k2-fsa:sherpa-onnx:v2.0.4")
    implementation("org.apache.commons:commons-compress:1.27.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
