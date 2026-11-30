plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.zuno.app"
    compileSdk = 36
    defaultConfig {
        // Dev placeholder; swap once before production (code namespace is separate).
        applicationId = "com.luqmankhokhar.zuno"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":feature-overlay"))
    implementation(project(":core-signals"))
    implementation(project(":feature-app-ui"))
}
