plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mmbazaar.admin.feature.inventory.data"
    compileSdk = 35
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:model"))
    implementation(project(":feature:inventory-domain"))
    implementation(project(":feature:catalog-domain"))
    implementation(project(":feature:catalog-domain"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
