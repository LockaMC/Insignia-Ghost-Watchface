plugins { id("com.android.application") }

android {
    namespace = "com.lockamc.insigniasensor"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.lockamc.insigniasensor"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation(files("libs/samsung-health-sensor-api.aar"))
    implementation("androidx.wear.watchface:watchface-complications-data-source:1.2.1")
    implementation("androidx.core:core:1.15.0")
}
