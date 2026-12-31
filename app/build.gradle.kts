plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.harshit.replynavigator"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.harshit.replynavigator"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
    }
}