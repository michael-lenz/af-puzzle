plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "space.nullvector.afpuzzle"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "space.nullvector.afpuzzle"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(project(":game"))
}
