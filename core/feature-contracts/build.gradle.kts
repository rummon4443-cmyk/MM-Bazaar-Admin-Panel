plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":feature:dashboard-domain"))
    implementation(project(":feature:auth-domain"))
    implementation(project(":feature:finance-domain"))
    implementation(project(":feature:marketing-domain"))
    implementation(project(":feature:orders-domain"))
    implementation(project(":feature:supplier-domain"))
    implementation(project(":feature:customer-domain"))
    implementation(project(":feature:catalog-domain"))
    implementation(project(":feature:inventory-domain"))
    implementation(project(":feature:operations-domain"))
    implementation(project(":feature:settings:settings-domain"))
}
