plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "app.telik.playbacklab"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.telik.playbacklab"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:13.1.0")
    testImplementation("junit:junit:4.13.2")
}
