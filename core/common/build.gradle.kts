plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.garudkavach.core.common"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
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
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    // JSR-330 annotations only (@Inject/@Singleton) — NOT the Hilt/Dagger plugin or
    // compiler. Keeps this module Hilt-free/lightweight while still letting
    // DefaultDispatcherProvider be constructor-injectable from downstream modules
    // that DO run the Dagger/Hilt annotation processor (see core:network's
    // CommonBindsModule, which @Binds it into the graph).
    implementation(libs.javax.inject)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
