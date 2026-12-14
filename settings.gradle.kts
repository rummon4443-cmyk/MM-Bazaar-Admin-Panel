pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral(); maven { url = uri("https://jitpack.io") } }
}
rootProject.name = "MMBazaarAdmin"
include(
    ":app",
    ":core:model",
    ":core:data",
    ":core:state",
    ":core:ui",
    ":feature:shell:shell-ui",
    ":feature:splash:splash-ui",
    ":feature:dashboard:dashboard-ui",
    ":feature:orders:orders-ui",
    ":feature:catalog:catalog-ui",
    ":feature:auth:auth-domain",
    ":feature:auth:auth-data",
    ":feature:auth:auth-ui",
    ":feature:marketing:marketing-domain",
    ":feature:marketing:marketing-data",
    ":feature:marketing:marketing-ui",
    ":feature:catalog:catalog-domain",
    ":feature:catalog:catalog-data",
    ":feature:orders:orders-domain",
    ":feature:orders:orders-data",
    ":feature:dashboard:dashboard-domain",
    ":feature:dashboard:dashboard-data",
    ":feature:supplier:supplier-domain",
    ":feature:supplier:supplier-data",
    ":feature:supplier:supplier-ui",
    ":feature:finance:finance-domain",
    ":feature:finance:finance-data",
    ":feature:customer:customer-domain",
    ":feature:customer:customer-data",
    ":feature:finance:finance-ui",
    ":feature:customer:customer-ui",
    ":feature:inventory:inventory-domain",
    ":feature:inventory:inventory-data",
    ":feature:inventory:inventory-ui",
    ":feature:operations:operations-domain",
    ":feature:operations:operations-data",
    ":feature:operations:operations-ui",
    ":feature:settings:settings-domain",
    ":feature:settings:settings-data",
    ":feature:settings:settings-ui"
)
