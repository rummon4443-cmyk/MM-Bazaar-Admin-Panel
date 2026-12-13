pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral(); maven { url = uri("https://jitpack.io") } }
}
rootProject.name = "MMBazaarAdmin"
include(":app", ":core:model", ":core:data", ":core:state", ":data:repository", ":feature:admin-ui", ":feature:catalog-domain", ":feature:orders-domain", ":feature:dashboard-domain", ":feature:supplier-domain", ":feature:finance-domain", ":feature:customer-domain", ":feature:inventory-domain")
