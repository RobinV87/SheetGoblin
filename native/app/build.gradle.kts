plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
 id("com.google.devtools.ksp")
}
android {
 namespace = "com.sheetgoblin"
 compileSdk = 35
 defaultConfig { applicationId = "com.sheetgoblin"; minSdk = 26; targetSdk = 35; versionCode = providers.gradleProperty("releaseVersionCode").orNull?.toInt() ?: 40; versionName = providers.gradleProperty("releaseVersionName").orNull ?: "0.1.0-beta.1" }
 val releaseKeystore = providers.environmentVariable("SHEETGOBLIN_KEYSTORE").orNull
 if (releaseKeystore != null) {
  signingConfigs.create("betaRelease") {
   storeFile = file(releaseKeystore)
   storeType = "PKCS12"
   storePassword = providers.environmentVariable("SHEETGOBLIN_STORE_PASSWORD").get()
   keyAlias = providers.environmentVariable("SHEETGOBLIN_KEY_ALIAS").get()
   keyPassword = providers.environmentVariable("SHEETGOBLIN_KEY_PASSWORD").get()
  }
  buildTypes.getByName("release").signingConfig = signingConfigs.getByName("betaRelease")
 }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
 implementation("androidx.room:room-runtime:2.7.2")
 implementation("androidx.room:room-ktx:2.7.2")
 ksp("androidx.room:room-compiler:2.7.2")
 if (providers.gradleProperty("goblinEnginePilot").orNull == "true") implementation("com.goblinengine:goblinengine-android:0.3.2")
 testImplementation("junit:junit:4.13.2")
 testImplementation("org.json:json:20240303")
}

android.sourceSets.getByName("main").java.srcDir(if (providers.gradleProperty("goblinEnginePilot").orNull == "true") "src/engineRuntime/java" else "src/legacyRuntime/java")
