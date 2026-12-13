package com.mmbazaar.admin.data.repository

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.data.repository.contracts.*
import com.mmbazaar.admin.domain.finance.FinanceRepository as FinanceDomainRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository as CustomerDomainRepository
import kotlinx.serialization.json.JsonObject

/**
 * Temporary compatibility adapters that expose feature-sized repository contracts
 * while existing screens are migrated away from AdminViewModel/AdminRepository.
 *
 * Each feature depends on its own interface. The legacy implementation remains the
 * single backend implementation until the feature's data module is extracted.
 */
class LegacyAuthRepository(private val source: AdminRepository) : AuthRepository {
    override suspend fun verifySessionOrLogin(email: String?, pass: String?) = source.verifySessionOrLogin(email, pass)
}

class LegacyOrdersRepository(private val source: AdminRepository) : OrdersRepository {
    override fun readCachedOrders() = source.readCachedOrders()
    override suspend fun fetchOrders() = source.fetchOrders()
    override suspend fun updateOrderStatus(orderId: String, newStatus: String) = source.updateOrderStatus(orderId, newStatus)
    override suspend fun handleRefund(order: Order, status: String) = source.handleRefund(order, status)
    override suspend fun deleteFullOrder(order: Order) = source.deleteFullOrder(order)
    override suspend fun saveOrderNote(orderId: String, note: String) = source.saveOrderNote(orderId, note)
    override suspend fun fetchSupplierFulfillment(orderId: String) = source.fetchSupplierFulfillment(orderId)
    override suspend fun saveSupplierFulfillment(orderId: String, supplierOrderId: String, status: String, courier: String, trackingId: String, note: String) =
        source.saveSupplierFulfillment(orderId, supplierOrderId, status, courier, trackingId, note)
    override suspend fun dispatchCourier(order: Order, service: String, trackingId: String) = source.dispatchCourier(order, service, trackingId)
}

class LegacyCatalogRepository(private val source: AdminRepository) : CatalogRepository {
    override fun readCachedProducts() = source.readCachedProducts()
    override fun readCachedCategories() = source.readCachedCategories()
    override suspend fun fetchProducts() = source.fetchProducts()
    override suspend fun fetchCategories() = source.fetchCategories()
    override suspend fun searchProductIds(query: String) = source.searchProductIds(query)
    override suspend fun adjustSimpleStock(id: String, current: Int, delta: Int) = source.adjustSimpleStock(id, current, delta)
    override suspend fun adjustVariantStock(product: Product, variantKey: String, delta: Int) = source.adjustVariantStock(product, variantKey, delta)
    override suspend fun saveProduct(id: String?, payload: JsonObject) = source.saveProduct(id, payload)
    override suspend fun deleteProduct(id: String) = source.deleteProduct(id)
    override suspend fun fetchCategoryReviews() = source.fetchCategoryReviews()
    override suspend fun runCategoryVisionBatch(limit: Int) = source.runCategoryVisionBatch(limit)
    override suspend fun approveCategoryReview(productId: String, categoryId: String) = source.approveCategoryReview(productId, categoryId)
    override suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) = source.saveCategory(id, name, order, active)
    override suspend fun deleteCategory(id: String) { source.deleteCategory(id); Unit }
    override suspend fun uploadImageToSupabaseStorage(bitmap: Bitmap) = source.uploadImageToSupabaseStorage(bitmap)
}

class LegacySupplierRepository(private val source: AdminRepository) : SupplierRepository {
    override suspend fun fetchSuppliers() = source.fetchSuppliers()
    override suspend fun saveSupplier(id: String?, payload: JsonObject) = source.saveSupplier(id, payload)
    override suspend fun deleteSupplier(id: String) = source.deleteSupplier(id)
    override suspend fun fetchSupplierSettlement(supplierId: String) = source.fetchSupplierSettlement(supplierId)
    override suspend fun recordSupplierCod(supplierId: String, orderId: String, supplierOrderRef: String, collected: Double, productCost: Double, deliveryCost: Double, otherDeductions: Double, note: String) =
        source.recordSupplierCod(supplierId, orderId, supplierOrderRef, collected, productCost, deliveryCost, otherDeductions, note)
    override suspend fun recordSupplierAdjustment(supplierId: String, deltaAmount: Double, orderId: String, reason: String) =
        source.recordSupplierAdjustment(supplierId, deltaAmount, orderId, reason)
    override suspend fun recordSupplierRemittance(supplierId: String, amount: Double, method: String, transactionRef: String, note: String) =
        source.recordSupplierRemittance(supplierId, amount, method, transactionRef, note)
    override suspend fun paySupplier(supplier: Supplier, amount: Double, note: String) = source.paySupplier(supplier, amount, note)
    override suspend fun resetSupplierBalance(id: String) = source.resetSupplierBalance(id)
    override suspend fun fetchResellhatSyncRuns() = source.fetchResellhatSyncRuns()
    override suspend fun fetchResellhatSyncEvents(runId: String) = source.fetchResellhatSyncEvents(runId)
    override suspend fun triggerResellhatSync(mode: String) = source.triggerResellhatSync(mode)
    override suspend fun backfillResellhatImageBatch(cursor: String?, limit: Int) = source.backfillResellhatImageBatch(cursor, limit)
}

class LegacyInventoryRepository(private val source: AdminRepository) : InventoryRepository {
    override suspend fun fetchOwnInventorySummary() = source.fetchOwnInventorySummary()
    override suspend fun recordOwnProductPurchase(productId: String, quantity: Int, unitCost: Double, vendorName: String, invoiceRef: String, note: String) =
        source.recordOwnProductPurchase(productId, quantity, unitCost, vendorName, invoiceRef, note)
    override suspend fun adjustOwnProductStock(productId: String, quantityDelta: Int, reason: String) =
        source.adjustOwnProductStock(productId, quantityDelta, reason)
}

class LegacyFinanceRepository(private val source: AdminRepository) : FinanceDomainRepository {
    override suspend fun fetchExpenses() = source.fetchExpenses()
    override suspend fun fetchDashboardFinancialSummary() = source.fetchDashboardFinancialSummary()
    override suspend fun addExpense(title: String, amount: Double) = source.addExpense(title, amount)
    override suspend fun deleteExpense(id: String) { source.deleteExpense(id); Unit }
}

class LegacyCustomerRepository(private val source: AdminRepository) : CustomerDomainRepository {
    override suspend fun fetchCustomerOrders() = source.fetchOrders()
    override suspend fun fetchCustomerProducts() = source.fetchProducts()
    override suspend fun fetchCustomerSettings() = source.fetchSettings().first
    override suspend fun fetchUsers() = source.fetchUsers()
    override suspend fun toggleBlockUser(id: String, currentlyBlocked: Boolean) = source.toggleBlockUser(id, currentlyBlocked)
    override suspend fun fetchReviews() = source.fetchReviews()
    override suspend fun replyReview(id: String, reply: String) = source.replyReview(id, reply)
    override suspend fun deleteReview(id: String, productId: String) = source.deleteReview(id, productId)
    override suspend fun fetchChats() = source.fetchChats()
    override suspend fun fetchChatMessages(chatId: String) = source.fetchChatMessages(chatId)
    override suspend fun markChatRead(chatId: String) = source.markChatRead(chatId)
    override suspend fun sendAdminChat(chatId: String, text: String) = source.sendAdminChat(chatId, text)
    override suspend fun triggerAutoWelcome(chat: ChatThread, settings: GlobalSettings) = source.triggerAutoWelcome(chat, settings)
}

class LegacyMarketingRepository(private val source: AdminRepository) : MarketingRepository {
    override suspend fun fetchBanners() = source.fetchBanners()
    override suspend fun fetchAds() = source.fetchAds()
    override suspend fun fetchCoupons() = source.fetchCoupons()
    override suspend fun fetchBundles() = source.fetchBundles()
    override suspend fun saveBanner(id: String?, payload: JsonObject) = source.saveBanner(id, payload)
    override suspend fun deleteBanner(id: String) { source.deleteBanner(id); Unit }
    override suspend fun saveAd(id: String?, payload: JsonObject) = source.saveAd(id, payload)
    override suspend fun deleteAd(id: String) { source.deleteAd(id); Unit }
    override suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) = source.saveCoupon(id, code, payload)
    override suspend fun deleteCoupon(id: String) { source.deleteCoupon(id); Unit }
    override suspend fun saveBundle(id: String?, payload: JsonObject) = source.saveBundle(id, payload)
    override suspend fun deleteBundle(id: String) { source.deleteBundle(id); Unit }
}

class LegacySettingsRepository(private val source: AdminRepository) : SettingsRepository {
    override suspend fun fetchSettings() = source.fetchSettings()
    override suspend fun saveSettings(settings: GlobalSettings) = source.saveSettings(settings)
    override suspend fun saveToggles(toggles: FeatureToggles) = source.saveToggles(toggles)
}

class LegacyOperationsRepository(private val source: AdminRepository) : OperationsRepository {
    override suspend fun fetchStaff() = source.fetchStaff()
    override suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String) = source.saveStaff(id, name, email, pass, role)
    override suspend fun toggleBlockStaff(id: String, makeActive: Boolean) = source.toggleBlockStaff(id, makeActive)
    override suspend fun fetchLogs() = source.fetchLogs()
    override suspend fun logActivity(action: String) = source.logActivity(action)
}
