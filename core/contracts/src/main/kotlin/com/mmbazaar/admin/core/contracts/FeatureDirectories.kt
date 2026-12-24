package com.mmbazaar.admin.core.contracts

import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.core.model.GlobalSettings
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.ResellhatSyncRun

/** Narrow cross-feature read contracts. Implemented by the owning feature and composed by the app. */
interface ProductCatalogDirectory {
    fun readCachedProducts(): List<Product>
    suspend fun fetchProducts(): List<Product>
}

interface CategoryDirectory {
    fun readCachedCategories(): List<Category>
    suspend fun fetchCategories(): List<Category>
}

interface StoreSettingsDirectory {
    suspend fun fetchStoreSettings(): GlobalSettings
    suspend fun saveStoreSettings(settings: GlobalSettings)
}

interface OrderMetricsDirectory {
    suspend fun fetchOrders(): List<Order>
}

interface SupplierSyncDirectory {
    suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun>
}

interface ProductCatalogDirectoryProvider {
    val productCatalogDirectory: ProductCatalogDirectory
}

interface CategoryDirectoryProvider {
    val categoryDirectory: CategoryDirectory
}

interface StoreSettingsDirectoryProvider {
    val storeSettingsDirectory: StoreSettingsDirectory
}

interface OrderMetricsDirectoryProvider {
    val orderMetricsDirectory: OrderMetricsDirectory
}

interface SupplierSyncDirectoryProvider {
    val supplierSyncDirectory: SupplierSyncDirectory
}
