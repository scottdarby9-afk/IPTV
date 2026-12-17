plugins {
 id("com.android.application") version "8.7.3"
 kotlin("android") version "2.0.21"
 kotlin("plugin.compose") version "2.0.21"
 kotlin("kapt") version "2.0.21"
}
android {
 namespace="tv.luma"
 compileSdk=35
 buildToolsVersion="35.0.0"
 defaultConfig { minSdk=23; targetSdk=35; versionCode=10; versionName="0.6.3" }
 buildTypes {
     create("performance") {
         initWith(getByName("release"))
         signingConfig=signingConfigs.getByName("debug")
         isMinifyEnabled=true
         proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
         matchingFallbacks += "release"
     }
 }
 buildFeatures { compose=true }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
}
kotlin { jvmToolchain(17) }
dependencies {
 implementation("io.coil-kt:coil-compose:2.7.0")
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.compose.material3:material3")
 implementation("androidx.tv:tv-material:1.0.0")
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
 implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
 implementation("androidx.room:room-ktx:2.6.1")
 kapt("androidx.room:room-compiler:2.6.1")
 listOf("exoplayer","exoplayer-hls","exoplayer-dash","ui").forEach { implementation("androidx.media3:media3-$it:1.5.1") }
 testImplementation("junit:junit:4.13.2")
}
