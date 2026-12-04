plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")

android {
    namespace = "com.rhymelab"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.rhymelab"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "0.6"
    }
    signingConfigs {
        if (!releaseKeystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = requireNotNull(releaseStorePassword) {
                    "ANDROID_KEYSTORE_PASSWORD is required when release signing is enabled"
                }
                keyAlias = requireNotNull(releaseKeyAlias) {
                    "ANDROID_KEY_ALIAS is required when release signing is enabled"
                }
                keyPassword = requireNotNull(releaseKeyPassword) {
                    "ANDROID_KEY_PASSWORD is required when release signing is enabled"
                }
            }
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = if (!releaseKeystorePath.isNullOrBlank()) {
                signingConfigs.getByName("release")
            } else {
                null
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
