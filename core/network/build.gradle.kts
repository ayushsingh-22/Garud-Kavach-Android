plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

import java.util.Properties

// Keep per-machine backend configuration out of version control. Gradle project
// properties take precedence, while local.properties supports Android Studio runs.
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.isFile) {
        localPropertiesFile.inputStream().use(::load)
    }
}

val renderApiBaseUrl = "https://garud-kavach-server.onrender.com/"
val localApiBaseUrl = "http://10.0.2.2:8080/"

// Render is the default for every build. Developers can opt into the emulator-local
// server with GARUD_BACKEND=local, or supply API_BASE_URL for a physical device/LAN host.
// Gradle project properties take precedence over local.properties.
val backend: String = ((project.findProperty("GARUD_BACKEND") as String?)
    ?: localProperties.getProperty("GARUD_BACKEND")
    ?: "render").lowercase()

require(backend == "render" || backend == "local") {
    "GARUD_BACKEND must be either 'render' or 'local' (was '$backend')"
}

val configuredApiBaseUrl = (project.findProperty("API_BASE_URL") as String?)
    ?: localProperties.getProperty("API_BASE_URL")
    ?: if (backend == "local") localApiBaseUrl else renderApiBaseUrl

require(configuredApiBaseUrl.startsWith("http://") || configuredApiBaseUrl.startsWith("https://")) {
    "API_BASE_URL must start with http:// or https://"
}

// Retrofit requires the base URL to end in '/'.
val apiBaseUrl = configuredApiBaseUrl.trimEnd('/') + "/"

android {
    namespace = "com.garudkavach.core.network"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:common"))

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.security.crypto)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
