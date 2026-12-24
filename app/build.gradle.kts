plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mmbazaar.admin"
    compileSdk = 36

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.mmbazaar.admin"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "2.0"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("universal") {
            dimension = "distribution"
            buildConfigField("boolean", "LOW_RAM_PROFILE", "false")
            minSdk = 24
            ndk {
                abiFilters += setOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            }
        }
        create("legacy") {
            dimension = "distribution"
            buildConfigField("boolean", "LOW_RAM_PROFILE", "true")
            minSdk = 23
            ndk {
                abiFilters += "armeabi-v7a"
            }
        }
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
    implementation(project(":core:contracts"))
    implementation(project(":feature:shell:shell-ui"))
    implementation(project(":feature:auth:auth-domain"))
    implementation(project(":feature:auth:auth-data"))
    implementation(project(":core:state"))
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":feature:dashboard:dashboard-domain"))
    implementation(project(":feature:dashboard:dashboard-data"))
    implementation(project(":feature:finance:finance-domain"))
    implementation(project(":feature:marketing:marketing-domain"))
    implementation(project(":feature:marketing:marketing-data"))
    implementation(project(":feature:finance:finance-data"))
    implementation(project(":feature:orders:orders-data"))
    implementation(project(":feature:customer:customer-domain"))
    implementation(project(":feature:catalog-studio:catalog-studio-ui"))
    implementation(project(":feature:catalog-studio:catalog-studio-domain"))
    implementation(project(":feature:catalog-studio:catalog-studio-data"))
    implementation(project(":feature:catalog:catalog-domain"))
    implementation(project(":feature:catalog:catalog-data"))
    implementation(project(":feature:category-management:category-management-domain"))
    implementation(project(":feature:category-management:category-management-data"))
    implementation(project(":feature:category-audit:category-audit-domain"))
    implementation(project(":feature:category-audit:category-audit-data"))
    implementation(project(":feature:category-review:category-review-domain"))
    implementation(project(":feature:category-review:category-review-data"))
    implementation(project(":feature:product-notifications:product-notifications-domain"))
    implementation(project(":feature:product-notifications:product-notifications-data"))
    implementation(project(":feature:own-products:own-products-domain"))
    implementation(project(":feature:own-products:own-products-data"))
    implementation(project(":feature:supplier-products:supplier-products-domain"))
    implementation(project(":feature:supplier-products:supplier-products-data"))
    implementation(project(":feature:inventory:inventory-domain"))
    implementation(project(":feature:inventory:inventory-data"))
    implementation(project(":feature:orders:orders-domain"))
    implementation(project(":feature:supplier:supplier-domain"))
    implementation(project(":feature:supplier:supplier-data"))
    implementation(project(":feature:customer:customer-data"))
    implementation(project(":feature:operations:operations-domain"))
    implementation(project(":feature:operations:operations-data"))
    implementation(project(":feature:settings:settings-domain"))
    implementation(project(":feature:settings:settings-data"))
    implementation("com.google.android.material:material:1.12.0")
    implementation("io.coil-kt:coil:2.7.0")
    testImplementation("junit:junit:4.13.2")
}
