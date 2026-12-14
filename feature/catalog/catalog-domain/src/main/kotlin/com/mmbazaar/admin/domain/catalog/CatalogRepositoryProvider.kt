package com.mmbazaar.admin.domain.catalog

/** Application composition boundary for the Catalog feature. */
interface CatalogRepositoryProvider {
    val catalogRepository: CatalogRepository
}
