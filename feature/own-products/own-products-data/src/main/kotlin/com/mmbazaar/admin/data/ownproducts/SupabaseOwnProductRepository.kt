package com.mmbazaar.admin.data.ownproducts

import android.util.Base64
import com.mmbazaar.admin.domain.ownproducts.Product
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepository
import com.mmbazaar.admin.domain.ownproducts.OwnProductPolicy
import com.mmbazaar.admin.core.model.Product as ProductDto
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Own-product data source. All mutations target own_products and its private cache. */
class SupabaseOwnProductRepository(private val client: SupabaseClient) : OwnProductRepository {
    private val json = client.json

    override suspend fun fetchProducts(): List<Product> {
        val pageSize = 500
        val all = mutableListOf<Product>()
        var offset = 0
        while (true) {
            val raw = client.get("rpc/admin_get_own_products", "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<ProductDto>>(raw).map(OwnProductMapper::toDomain)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        client.saveCache("own_products", json.encodeToString(all.map(OwnProductMapper::toDto)))
        return all
    }

    override suspend fun saveProduct(product: Product): Product {
        val isNew = product.id.isBlank()
        val normalized = OwnProductPolicy.normalize(product)
        val saved = normalized.copy(id = product.id.ifBlank { UUID.randomUUID().toString() })
        val body = json.encodeToString(OwnProductMapper.toDto(saved))
        if (isNew) client.post("own_products", body, returnRepresentation = false)
        else client.patch("own_products?id=eq.${product.id}", body, returnRepresentation = false)
        logActivity(if (isNew) "নিজস্ব পণ্য তৈরি" else "নিজস্ব পণ্য আপডেট")
        return saved
    }

    override suspend fun deleteProduct(id: String) {
        client.delete("own_products?id=eq.$id")
        logActivity("নিজস্ব পণ্য ডিলিট")
        fetchProducts()
    }

    override suspend fun setStock(id: String, stock: Int) {
        val body = buildJsonObject { put("stock", stock.coerceAtLeast(0)) }.toString()
        client.patch("own_products?id=eq.$id", body, returnRepresentation = false)
        logActivity("নিজস্ব পণ্যের স্টক আপডেট")
    }

    private suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", ownProductNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString(),
                returnRepresentation = false
            )
        }
    }

    override suspend fun uploadImage(imageJpeg: ByteArray): String {
        require(imageJpeg.isNotEmpty()) { "ছবির ডেটা খালি" }
        val payload = buildJsonObject {
            put("content_type", "image/jpeg")
            put("image_base64", Base64.encodeToString(imageJpeg, Base64.NO_WRAP))
        }.toString()
        val response = client.invokeFunction("admin-image-upload", payload)
        return json.parseToJsonElement(response).jsonObject["public_url"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("Supabase Storage URL পাওয়া যায়নি")
    }
}

private fun ownProductNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
