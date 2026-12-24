package com.mmbazaar.admin.data.supplier

import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.ResellhatSyncEvent
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.model.SupplierPaymentHistory
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import com.mmbazaar.admin.domain.supplier.SupplierBalancePolicy
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Supplier-owned Supabase implementation preserving settlement and sync contracts. */
class SupabaseSupplierRepository(
    private val client: SupabaseClient
) : SupplierRepository {
    private val json = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override suspend fun fetchSuppliers(): List<Supplier> =
        fetchAllRows("suppliers?select=*&order=created_at.desc")

    /** Supplier-owned data boundary: own-stock rows are excluded from supplier screens. */
    override suspend fun fetchSupplierProducts(): List<Product> {
        val products = fetchAllRows<Product>("rpc/admin_get_products")
            .filter { !it.supplier_id.isNullOrBlank() && it.supplier_id != "own" }
        client.saveCache("supplier_products", json.encodeToString(products))
        return products
    }

    override suspend fun fetchSupplierOrders(): List<Order> {
        val orders = fetchAllRows<Order>("rpc/admin_get_orders?select=*")
        client.saveCache("orders", json.encodeToString(orders))
        return orders
    }

    override suspend fun saveSupplier(id: String?, payload: String) {
        val body = json.parseToJsonElement(payload).jsonObject.toString()
        if (id == null) client.post("suppliers", body)
        else client.patch("suppliers?id=eq.$id", body)
    }

    override suspend fun deleteSupplier(id: String) {
        client.rpc(
            "admin_detach_supplier_products",
            buildJsonObject { put("p_supplier_id", id) }.toString()
        )
        client.delete("suppliers?id=eq.$id")
    }

    override suspend fun fetchSupplierSettlement(supplierId: String): String {
        val raw = client.rpc(
            "admin_get_supplier_settlement",
            buildJsonObject { put("p_supplier_id", supplierId) }.toString()
        )
        return raw
    }

    override suspend fun recordSupplierCod(
        supplierId: String,
        orderId: String,
        supplierOrderRef: String,
        collected: Double,
        productCost: Double,
        deliveryCost: Double,
        otherDeductions: Double,
        note: String
    ) {
        require(supplierId.isNotBlank() && orderId.isNotBlank()) { "সাপ্লায়ার ও অর্ডার নির্বাচন করুন" }
        require(listOf(collected, productCost, deliveryCost, otherDeductions).all { it.isFinite() && it >= 0.0 }) {
            "COD হিসাবের পরিমাণগুলো সঠিক হতে হবে"
        }
        client.rpc(
            "admin_record_supplier_cod",
            buildJsonObject {
                put("p_supplier_id", supplierId)
                put("p_order_id", orderId.trim())
                put("p_supplier_order_ref", supplierOrderRef.trim())
                put("p_collected_amount", collected)
                put("p_product_cost", productCost)
                put("p_delivery_cost", deliveryCost)
                put("p_other_deductions", otherDeductions)
                put("p_note", note.trim())
            }.toString()
        )
        logActivity("সাপ্লায়ার COD হিসাব: #${orderId.take(8)} ৳${collected.toInt()}")
    }

    override suspend fun recordSupplierAdjustment(
        supplierId: String,
        deltaAmount: Double,
        orderId: String,
        reason: String
    ) {
        require(supplierId.isNotBlank()) { "সাপ্লায়ার নির্বাচন করুন" }
        require(deltaAmount.isFinite() && deltaAmount != 0.0) { "সমন্বয়ের পরিমাণ সঠিক নয়" }
        require(reason.isNotBlank()) { "সমন্বয়ের কারণ লিখুন" }
        client.rpc(
            "admin_record_supplier_adjustment",
            buildJsonObject {
                put("p_supplier_id", supplierId)
                put("p_delta_amount", deltaAmount)
                if (orderId.isBlank()) put("p_order_id", JsonNull)
                else put("p_order_id", orderId.trim())
                put("p_reason", reason.trim())
            }.toString()
        )
        logActivity("সাপ্লায়ার হিসাব সমন্বয়: ${deltaAmount.toInt()} ৳")
    }

    override suspend fun recordSupplierRemittance(
        supplierId: String,
        amount: Double,
        method: String,
        transactionRef: String,
        note: String
    ) {
        require(supplierId.isNotBlank()) { "সাপ্লায়ার নির্বাচন করুন" }
        require(amount.isFinite() && amount > 0.0) { "জমার পরিমাণ শূন্যের বেশি হতে হবে" }
        require(method.isNotBlank()) { "পেমেন্ট পদ্ধতি নির্বাচন করুন" }
        client.rpc(
            "admin_record_supplier_remittance",
            buildJsonObject {
                put("p_supplier_id", supplierId)
                put("p_amount", amount)
                put("p_method", method)
                put("p_transaction_ref", transactionRef.trim())
                put("p_note", note.trim())
            }.toString()
        )
        logActivity("সাপ্লায়ার থেকে টাকা গ্রহণ: ৳${amount.toInt()} ($method)")
    }

    override suspend fun paySupplier(supplier: Supplier, amount: Double, note: String) {
        if (!amount.isFinite() || amount <= 0 || amount > SupplierBalancePolicy.dueAmount(supplier.total_bill, supplier.total_paid)) {
            throw Exception("বাকির চেয়ে বেশি পেমেন্ট করা যাবে না")
        }
        val history = supplier.payment_history +
            SupplierPaymentHistory(amount, note, supplierNowIso())
        val body = buildJsonObject {
            put("total_paid", supplier.total_paid + amount)
            put("payment_history", json.encodeToJsonElement(history))
        }.toString()
        client.patch("suppliers?id=eq.${supplier.id}", body)
        logActivity("সাপ্লায়ার পেমেন্ট: ${supplier.name} ৳${amount.toInt()}")
    }

    override suspend fun resetSupplierBalance(id: String) {
        client.patch(
            "suppliers?id=eq.$id",
            """{"total_bill":0,"total_paid":0,"payment_history":[]}"""
        )
    }

    override suspend fun fetchResellhatSyncRuns(): List<ResellhatSyncRun> =
        fetchAllRows("resellhat_sync_runs?select=*&order=started_at.desc&limit=30")

    override suspend fun fetchResellhatSyncEvents(runId: String): List<ResellhatSyncEvent> =
        fetchAllRows("resellhat_sync_events?select=*&run_id=eq.$runId&order=created_at.desc&limit=100")

    override suspend fun triggerResellhatSync(mode: String): String {
        val response = client.invokeFunction(
            "resellhat-sync",
            """{"action":"sync","mode":"$mode"}"""
        )
        return response
    }

    override suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int): String {
        val payload = buildJsonObject {
            if (cursor.isNullOrBlank()) put("cursor", JsonNull) else put("cursor", cursor)
            put("limit", limit.coerceIn(1, 20))
        }.toString()
        val response = client.invokeFunction("resellhat-image-backfill", payload)
        return response
    }

    private suspend fun logActivity(action: String) {
        runCatching {
            client.post(
                "activity_logs",
                buildJsonObject {
                    put("action", action)
                    put("at", supplierNowIso())
                    put("by", client.currentUserEmail ?: "Admin")
                }.toString()
            )
        }
    }
}

private fun supplierNowIso(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
