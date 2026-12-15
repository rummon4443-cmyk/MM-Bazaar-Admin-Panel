package com.mmbazaar.admin.data.inventory

import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.inventory.InventoryRepository
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.data.model.Product
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject

/** Direct Supabase implementation for own-inventory ledger operations. */
class SupabaseInventoryRepository(
    private val client: SupabaseClient,
    private val catalogRepository: CatalogRepository
) : InventoryRepository {
    private val json = client.json

    override fun readCachedProducts(): List<Product> = catalogRepository.readCachedProducts()

    override suspend fun fetchProducts(): List<Product> = catalogRepository.fetchProducts()



    override suspend fun fetchOwnInventorySummary(): JsonObject =
        json.parseToJsonElement(
            client.rpc("admin_get_own_inventory_summary", "{}")
        ).jsonObject

    override suspend fun recordOwnProductPurchase(
        productId: String,
        quantity: Int,
        unitCost: Double,
        vendorName: String,
        invoiceRef: String,
        note: String
    ) {
        require(productId.isNotBlank()) { "পণ্য নির্বাচন করুন" }
        require(quantity > 0) { "ক্রয়ের পরিমাণ শূন্যের বেশি হতে হবে" }
        require(unitCost.isFinite() && unitCost > 0.0) { "একক ক্রয়মূল্য সঠিক নয়" }
        require(vendorName.isNotBlank()) { "সরবরাহকারীর নাম লিখুন" }
        client.rpc(
            "admin_record_own_product_purchase",
            buildJsonObject {
                put("p_product_id", productId)
                put("p_quantity", quantity)
                put("p_unit_cost", unitCost)
                put("p_vendor_name", vendorName.trim())
                put("p_invoice_ref", invoiceRef.trim())
                put("p_note", note.trim())
            }.toString()
        )
    }

    override suspend fun adjustOwnProductStock(
        productId: String,
        quantityDelta: Int,
        reason: String
    ) {
        require(productId.isNotBlank()) { "পণ্য নির্বাচন করুন" }
        require(quantityDelta != 0) { "স্টক পরিবর্তনের পরিমাণ শূন্য হতে পারবে না" }
        require(reason.isNotBlank()) { "স্টক পরিবর্তনের কারণ লিখুন" }
        client.rpc(
            "admin_adjust_own_product_stock",
            buildJsonObject {
                put("p_product_id", productId)
                put("p_quantity_delta", quantityDelta)
                put("p_reason", reason.trim())
            }.toString()
        )
    }
}
