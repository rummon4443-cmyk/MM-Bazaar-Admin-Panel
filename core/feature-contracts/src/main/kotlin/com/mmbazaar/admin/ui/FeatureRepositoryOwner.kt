package com.mmbazaar.admin.ui

import com.mmbazaar.admin.domain.auth.AuthRepository
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.dashboard.DashboardRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.inventory.InventoryRepository
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.domain.settings.SettingsControlCenterRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository

/** Application composition contract for feature-owned repositories. */
interface FeatureRepositoryOwner {
    val dashboardRepository: DashboardRepository
    val authRepository: AuthRepository
    val inventoryRepository: InventoryRepository
    val catalogRepository: CatalogRepository
    val supplierRepository: SupplierRepository
    val ordersRepository: OrdersRepository
    val financeRepository: FinanceRepository
    val customerRepository: CustomerRepository
    val settingsRepository: SettingsRepository
    val settingsControlCenterRepository: SettingsControlCenterRepository
    val operationsRepository: OperationsRepository
    val marketingRepository: MarketingRepository
}
