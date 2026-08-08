plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.garudkavach.core.notifications"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        compose = true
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
    implementation(project(":core:network"))
    implementation(project(":core:auth"))
    implementation(project(":core:designsystem"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// Notification channels + device-token registration (this module's real, Firebase-independent
// half) are implemented. The other half — an actual FirebaseMessagingService subclass — is
// intentionally NOT added yet: the `com.google.gms.google-services` Gradle plugin hard-fails
// the build if `app/google-services.json` doesn't exist, and Firebase's own FirebaseInitProvider
// can crash app startup if the SDK initializes without real project config. Once a real Firebase
// project's google-services.json is dropped into `app/`, uncomment the plugin application in
// app/build.gradle.kts, add `libs.firebase.bom`/`libs.firebase.messaging.ktx` here, and add a
// GkFirebaseMessagingService (onNewToken -> DeviceTokenRegistrar, onMessageReceived -> post via
// NotificationChannels) registered in app's AndroidManifest.xml.
