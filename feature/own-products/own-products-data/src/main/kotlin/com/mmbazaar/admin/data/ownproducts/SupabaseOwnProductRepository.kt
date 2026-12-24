package com.mmbazaar.admin.data.ownproducts

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** Own-product data source. It calls only the own-catalog RPC and owns its cache key. */
class SupabaseOwnProductRepository(private val client: SupabaseClient) : OwnProductRepository {
    private val json = client.json

    override suspend fun fetchProducts(): List<Product> {
        val pageSize = 500
        val all = mutableListOf<Product>()
        var offset = 0
        while (true) {
            val raw = client.get("rpc/admin_get_own_products", "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<Product>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        client.saveCache("own_products", json.encodeToString(all))
        return all
    }
}
