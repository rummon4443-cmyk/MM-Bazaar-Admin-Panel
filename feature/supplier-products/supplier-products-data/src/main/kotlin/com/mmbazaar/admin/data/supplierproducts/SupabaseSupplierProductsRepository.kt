package com.mmbazaar.admin.data.supplierproducts

import com.mmbazaar.admin.domain.supplierproducts.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepository
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductPolicy
import com.mmbazaar.admin.core.model.Product as ProductDto
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Supplier-product data source. All mutations target supplier_products and its private cache. */
class SupabaseSupplierProductsRepository(private val client: SupabaseClient) : SupplierProductsRepository {
    private val json = client.json

    override suspend fun fetchProducts(): List<Product> {
        val pageSize = 500
        val all = mutableListOf<Product>()
        var offset = 0
        while (true) {
            val raw = client.get("rpc/admin_get_supplier_products", "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<ProductDto>>(raw).map(SupplierProductMapper::toDomain)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        client.saveCache("supplier_products", json.encodeToString(all.map(SupplierProductMapper::toDto)))
        return all
    }

    override suspend fun saveProduct(product: Product): Product {
        val isNew = product.id.isBlank()
        val normalized = SupplierProductPolicy.normalize(product)
        val saved = normalized.copy(id = product.id.ifBlank { UUID.randomUUID().toString() })
        val body = json.encodeToString(SupplierProductMapper.toDto(saved))
        if (isNew) client.post("supplier_products", body, returnRepresentation = false)
        else client.patch("supplier_products?id=eq.${product.id}", body, returnRepresentation = false)
        logActivity(if (isNew) "সাপ্লায়ার পণ্য তৈরি" else "সাপ্লায়ার পণ্য আপডেট")
        return saved
    }

    override suspend fun deleteProduct(id: String) {
        client.delete("supplier_products?id=eq.$id")
        logActivity("সাপ্লায়ার পণ্য ডিলিট")
        fetchProducts()
    }

    override suspend fun setStock(id: String, stock: Int) {
        val body = buildJsonObject { put("stock", stock.coerceAtLeast(0)) }.toString()
        client.patch("supplier_products?id=eq.$id", body, returnRepresentation = false)
        logActivity("সাপ্লায়ার পণ্যের স্টক আপডেট")
    }

    private suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", supplierProductNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString(),
                returnRepresentation = false
            )
        }
    }
}

private fun supplierProductNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
