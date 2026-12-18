plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.mmbazaar.admin.feature.dashboard"
    compileSdk = 35
    defaultConfig { minSdk = 23 }
    buildFeatures { viewBinding = true }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:model"))
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.gridlayout:gridlayout:1.0.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("io.coil-kt:coil:2.7.0")
    implementation(project(":feature:dashboard:dashboard-domain"))
    implementation(project(":feature:dashboard:section-search"))
    implementation(project(":feature:dashboard:section-business-header"))
    implementation(project(":feature:dashboard:section-metrics"))
    implementation(project(":feature:dashboard:section-executive"))
    implementation(project(":feature:dashboard:section-analytics"))
    implementation(project(":feature:dashboard:section-alerts"))
    implementation(project(":feature:dashboard:section-inventory"))
    implementation(project(":feature:dashboard:section-customers"))
    implementation(project(":feature:dashboard:section-finance"))
    implementation(project(":feature:dashboard:section-live-report"))
    implementation(project(":feature:dashboard:section-insights"))
    implementation(project(":feature:dashboard:section-activity"))
    implementation(project(":feature:dashboard:section-report-center"))
    implementation(project(":feature:dashboard:section-expense-summary"))
    implementation(project(":feature:dashboard:section-recent-expenses"))
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
    testImplementation("junit:junit:4.13.2")
}
