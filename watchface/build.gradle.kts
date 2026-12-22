plugins { id("com.android.application") }

android {
    namespace = "com.lockamc.insigniaghost"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.lockamc.insigniaghost"
        minSdk = 34
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}
