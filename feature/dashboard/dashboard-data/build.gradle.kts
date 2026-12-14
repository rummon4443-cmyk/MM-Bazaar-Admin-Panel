plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":feature:dashboard:dashboard-domain"))
    implementation(project(":feature:orders:orders-domain"))
    implementation(project(":feature:catalog:catalog-domain"))
    implementation(project(":feature:supplier:supplier-domain"))
    implementation(project(":feature:customer:customer-domain"))
    implementation(project(":feature:finance:finance-domain"))
    implementation(project(":feature:operations:operations-domain"))
}
