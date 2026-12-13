plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }
android { namespace = "com.mmbazaar.admin.feature.marketing"; compileSdk = 35; defaultConfig { minSdk = 24 }; compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget = "17" } }
dependencies {
 implementation(project(":core:ui")); implementation(project(":core:model"));
 implementation(project(":feature:marketing-domain"))
 implementation("com.google.android.material:material:1.12.0"); implementation("androidx.appcompat:appcompat:1.7.0"); implementation("androidx.recyclerview:recyclerview:1.3.2"); implementation("androidx.fragment:fragment-ktx:1.8.5"); implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7"); implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7"); implementation("androidx.core:core-ktx:1.15.0"); implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0"); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1"); implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3"); implementation("io.coil-kt:coil:2.7.0"); testImplementation("junit:junit:4.13.2")
}