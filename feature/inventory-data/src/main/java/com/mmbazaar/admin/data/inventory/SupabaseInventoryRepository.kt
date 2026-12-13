package com.mmbazaar.admin.data.inventory

import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.inventory.InventoryRepository
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject

/** Direct Supabase implementation for own-inventory ledger operations. */
class SupabaseInventoryRepository(
    private val client: SupabaseClient
) : InventoryRepository {
    private val json = client.json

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
