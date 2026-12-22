plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "org.afpuzzle.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "org.afpuzzle.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
}
