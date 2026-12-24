plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.mmbazaar.admin.feature.shell"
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
    implementation(project(":core:data"))
    implementation(project(":core:state"))
    implementation(project(":feature:auth:auth-ui"))
    implementation(project(":feature:dashboard:dashboard-ui"))
    implementation(project(":feature:orders:orders-ui"))
    implementation(project(":feature:catalog:catalog-ui"))
    implementation(project(":feature:category-management:category-management-ui"))
    implementation(project(":feature:category-audit:category-audit-ui"))
    implementation(project(":feature:category-review:category-review-ui"))
    implementation(project(":feature:product-notifications:product-notifications-ui"))
    implementation(project(":feature:own-products:own-products-ui"))
    implementation(project(":feature:supplier-products:supplier-products-ui"))
    implementation(project(":feature:marketing:marketing-ui"))
    implementation(project(":feature:settings:settings-ui"))
    implementation(project(":feature:operations:operations-ui"))
    implementation(project(":feature:customer:customer-ui"))
    implementation(project(":feature:finance:finance-ui"))
    implementation(project(":feature:supplier:supplier-ui"))
    implementation(project(":feature:inventory:inventory-ui"))
    implementation("com.github.Dimezis:BlurView:version-3.2.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
    testImplementation("junit:junit:4.13.2")
}
