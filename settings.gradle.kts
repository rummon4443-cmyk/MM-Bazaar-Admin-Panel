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
    ":data:repository",
    ":feature:admin-shell-ui",
    ":feature:dashboard-ui",
    ":feature:orders-ui",
    ":feature:catalog-ui",
    ":feature:management-ui",
    ":feature:catalog-domain",
    ":feature:orders-domain",
    ":feature:dashboard-domain",
    ":feature:supplier-domain",
    ":feature:finance-domain",
    ":feature:customer-domain",
    ":feature:finance-ui",
    ":feature:customer-ui",
    ":feature:inventory-domain"
)
