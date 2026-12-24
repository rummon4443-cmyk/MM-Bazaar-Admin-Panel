package com.mmbazaar.admin.data.supplierproducts

import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepository
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/** Supplier-product data source. All mutations target supplier_products and its private cache. */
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

    override suspend fun saveProduct(product: Product): Product {
        require(!product.supplier_id.isNullOrBlank() && product.supplier_id != "own") {
            "সাপ্লায়ার পণ্যের জন্য supplier_id আবশ্যক"
        }
        val saved = product.copy(id = product.id.ifBlank { UUID.randomUUID().toString() })
        val body = json.encodeToString(saved)
        if (product.id.isBlank()) client.post("supplier_products", body, returnRepresentation = false)
        else client.patch("supplier_products?id=eq.${product.id}", body, returnRepresentation = false)
        return saved
    }

    override suspend fun deleteProduct(id: String) {
        client.delete("supplier_products?id=eq.$id")
        client.saveCache("supplier_products", json.encodeToString(fetchProducts()))
    }

    override suspend fun setStock(id: String, stock: Int) {
        val body = buildJsonObject { put("stock", stock.coerceAtLeast(0)) }.toString()
        client.patch("supplier_products?id=eq.$id", body, returnRepresentation = false)
    }
}
