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
    ":core:feature-contracts",
    ":core:ui",
    ":feature:admin-shell-ui",
    ":feature:dashboard-ui",
    ":feature:orders-ui",
    ":feature:catalog-ui",
    ":feature:auth-domain",
    ":feature:auth-data",
    ":feature:auth-ui",
    ":feature:marketing-domain",
    ":feature:marketing-data",
    ":feature:marketing-ui",
    ":feature:catalog-domain",
    ":feature:catalog-data",
    ":feature:orders-domain",
    ":feature:orders-data",
    ":feature:dashboard-domain",
    ":feature:dashboard-data",
    ":feature:supplier-domain",
    ":feature:supplier-data",
    ":feature:supplier-ui",
    ":feature:finance-domain",
    ":feature:finance-data",
    ":feature:customer-domain",
    ":feature:customer-data",
    ":feature:finance-ui",
    ":feature:customer-ui",
    ":feature:inventory-domain",
    ":feature:inventory-data",
    ":feature:inventory-ui",
    ":feature:operations-domain",
    ":feature:operations-data",
    ":feature:operations-ui",
    ":feature:settings:settings-domain",
    ":feature:settings:settings-data",
    ":feature:settings:settings-ui"
)
