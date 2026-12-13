plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mmbazaar.admin"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.mmbazaar.admin"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "2.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":feature:admin-shell-ui"))
    implementation(project(":feature:auth-domain"))
    implementation(project(":feature:auth-data"))
    implementation(project(":core:state"))
    implementation(project(":core:feature-contracts"))
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":feature:dashboard-domain"))
    implementation(project(":feature:dashboard-data"))
    implementation(project(":feature:finance-domain"))
    implementation(project(":feature:marketing-domain"))
    implementation(project(":feature:marketing-data"))
    implementation(project(":feature:finance-data"))
    implementation(project(":feature:orders-data"))
    implementation(project(":feature:customer-domain"))
    implementation(project(":feature:catalog-domain"))
    implementation(project(":feature:catalog-data"))
    implementation(project(":feature:inventory-domain"))
    implementation(project(":feature:inventory-data"))
    implementation(project(":feature:orders-domain"))
    implementation(project(":feature:supplier-domain"))
    implementation(project(":feature:supplier-data"))
    implementation(project(":feature:customer-data"))
    implementation(project(":feature:operations-domain"))
    implementation(project(":feature:operations-data"))
    implementation(project(":feature:settings:settings-domain"))
    implementation(project(":feature:settings:settings-data"))
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
}
