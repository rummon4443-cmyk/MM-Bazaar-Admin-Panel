package com.mmbazaar.admin.data.supplierproducts

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** Supplier-product data source. It calls only the supplier-catalog RPC and owns its cache key. */
class SupabaseSupplierProductsRepository(private val client: SupabaseClient) : SupplierProductsRepository {
    private val json = client.json

    override suspend fun fetchProducts(): List<Product> {
        val pageSize = 500
        val all = mutableListOf<Product>()
        var offset = 0
        while (true) {
            val raw = client.get("rpc/admin_get_supplier_products", "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<Product>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        client.saveCache("supplier_products", json.encodeToString(all))
        return all
    }
}
