package com.mmbazaar.admin.domain.catalog

import com.mmbazaar.admin.core.contracts.ProductCatalogDirectory
import com.mmbazaar.admin.core.contracts.CategoryDirectory
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.Product

/** Read-only shared catalog directory. Product writes belong to own/supplier feature repositories. */
interface CatalogRepository : ProductCatalogDirectory, CategoryDirectory {
    override fun readCachedProducts(): List<Product>
    override fun readCachedCategories(): List<Category>
    override suspend fun fetchProducts(): List<Product>
    override suspend fun fetchCategories(): List<Category>
}
