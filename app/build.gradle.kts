plugins { id("com.android.application") }
android {
 namespace = "com.s23hype.iosvolume"
 compileSdk { version = release(36) }
 defaultConfig { applicationId = "com.s23hype.iosvolume.universal"; minSdk = 33; targetSdk = 36; versionCode = 2; versionName = "0.2.0-alpha" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}