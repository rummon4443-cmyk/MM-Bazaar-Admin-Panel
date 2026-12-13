plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.mmbazaar.admin.feature.settings"
    compileSdk = 35
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:feature-contracts"))
    implementation(project(":feature:settings:settings-domain"))
    implementation(project(":feature:dashboard-domain"))
    implementation(project(":feature:orders-domain"))
    implementation(project(":feature:catalog-domain"))
    implementation(project(":feature:customer-domain"))
    implementation(project(":feature:finance-domain"))
    implementation(project(":feature:operations-domain"))
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
}
