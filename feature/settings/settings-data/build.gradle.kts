plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mmbazaar.admin.feature.settings.data"
    compileSdk = 35
    defaultConfig { minSdk = 23 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:model"))
    implementation(project(":feature:settings:settings-domain"))
    implementation(project(":feature:orders:orders-domain"))
    implementation(project(":feature:catalog:catalog-domain"))
    implementation(project(":feature:customer:customer-domain"))
    implementation(project(":feature:operations:operations-domain"))
    implementation(project(":feature:finance:finance-domain"))
    implementation(project(":feature:dashboard:dashboard-domain"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
