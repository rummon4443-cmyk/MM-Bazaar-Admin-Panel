package com.mmbazaar.admin

import android.app.Application
import android.app.ActivityManager
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.android.material.color.DynamicColors
import com.mmbazaar.admin.core.contracts.ProductCatalogDirectory
import com.mmbazaar.admin.core.contracts.ProductCatalogDirectoryProvider
import com.mmbazaar.admin.core.contracts.CategoryDirectory
import com.mmbazaar.admin.core.contracts.CategoryDirectoryProvider
import com.mmbazaar.admin.core.contracts.StoreSettingsDirectory
import com.mmbazaar.admin.core.contracts.StoreSettingsDirectoryProvider
import com.mmbazaar.admin.core.contracts.OrderMetricsDirectory
import com.mmbazaar.admin.core.contracts.OrderMetricsDirectoryProvider
import com.mmbazaar.admin.core.contracts.SupplierSyncDirectory
import com.mmbazaar.admin.core.contracts.SupplierSyncDirectoryProvider
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.remote.SupabaseClientProvider
import com.mmbazaar.admin.catalogstudio.domain.CatalogStudioRepositoryProvider
import com.mmbazaar.admin.catalogstudio.domain.CatalogStudioRepository
import com.mmbazaar.admin.catalogstudio.data.SupabaseCatalogStudioRepository
import com.mmbazaar.admin.data.remote.RealtimeTableEvents
import com.mmbazaar.admin.data.dashboard.FeatureDashboardRepository
import com.mmbazaar.admin.domain.dashboard.DashboardRepository
import com.mmbazaar.admin.domain.dashboard.DashboardDataSources
import com.mmbazaar.admin.data.auth.SupabaseAuthRepository
import com.mmbazaar.admin.domain.auth.AuthRepository
import com.mmbazaar.admin.domain.auth.AuthRepositoryProvider
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import com.mmbazaar.admin.domain.categorymanagement.CategoryManagementRepository
import com.mmbazaar.admin.domain.categorymanagement.CategoryManagementRepositoryProvider
import com.mmbazaar.admin.data.categorymanagement.SupabaseCategoryManagementRepository
import com.mmbazaar.admin.domain.categoryaudit.CategoryAuditRepository
import com.mmbazaar.admin.domain.categoryaudit.CategoryAuditRepositoryProvider
import com.mmbazaar.admin.data.categoryaudit.SupabaseCategoryAuditRepository
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewRepository
import com.mmbazaar.admin.domain.categoryreview.CategoryReviewRepositoryProvider
import com.mmbazaar.admin.data.categoryreview.SupabaseCategoryReviewRepository
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsRepository
import com.mmbazaar.admin.domain.productnotifications.ProductNotificationsRepositoryProvider
import com.mmbazaar.admin.data.productnotifications.SupabaseProductNotificationsRepository
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepository
import com.mmbazaar.admin.domain.ownproducts.OwnProductRepositoryProvider
import com.mmbazaar.admin.data.ownproducts.SupabaseOwnProductRepository
import com.mmbazaar.admin.domain.customer.CustomerRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEvents
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import com.mmbazaar.admin.domain.finance.FinanceRepositoryProvider
import com.mmbazaar.admin.domain.inventory.InventoryRepositoryProvider
import com.mmbazaar.admin.domain.marketing.MarketingRepositoryProvider
import com.mmbazaar.admin.domain.operations.OperationsRepositoryProvider
import com.mmbazaar.admin.domain.operations.OperationsRealtimeEvents
import com.mmbazaar.admin.domain.operations.OperationsRealtimeEventsProvider
import com.mmbazaar.admin.domain.orders.OrdersRepositoryProvider
import com.mmbazaar.admin.domain.settings.SettingsRepositoryProvider
import com.mmbazaar.admin.domain.supplier.SupplierRepositoryProvider
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepository
import com.mmbazaar.admin.domain.supplierproducts.SupplierProductsRepositoryProvider
import com.mmbazaar.admin.data.supplierproducts.SupabaseSupplierProductsRepository
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository
import com.mmbazaar.admin.domain.inventory.InventoryRepository
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.domain.orders.OrdersRepository
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.domain.supplier.SupplierRepository
import com.mmbazaar.admin.data.finance.SupabaseFinanceRepository
import com.mmbazaar.admin.data.customer.SupabaseCustomerRepository
import com.mmbazaar.admin.data.inventory.SupabaseInventoryRepository
import com.mmbazaar.admin.data.marketing.SupabaseMarketingRepository
import com.mmbazaar.admin.data.catalog.SupabaseCatalogRepository
import com.mmbazaar.admin.data.operations.SupabaseOperationsRepository
import com.mmbazaar.admin.data.orders.SupabaseOrdersRepository
import com.mmbazaar.admin.data.orders.SupabaseOrderMetricsDirectory
import com.mmbazaar.admin.data.settings.SupabaseSettingsRepository
import com.mmbazaar.admin.composition.settings.FeatureSettingsControlCenterRepository
import com.mmbazaar.admin.domain.settings.SettingsControlCenterRepository
import com.mmbazaar.admin.data.supplier.SupabaseSupplierRepository

class MMBazaarAdminApp : Application(),
    ImageLoaderFactory,
    AuthRepositoryProvider,
    CatalogRepositoryProvider,
    CategoryManagementRepositoryProvider,
    CategoryAuditRepositoryProvider,
    CategoryReviewRepositoryProvider,
    ProductNotificationsRepositoryProvider,
    OwnProductRepositoryProvider,
    CustomerRepositoryProvider,
    DashboardRepositoryProvider,
    DashboardRealtimeEventsProvider,
    FinanceRepositoryProvider,
    InventoryRepositoryProvider,
    MarketingRepositoryProvider,
    OperationsRepositoryProvider,
    OperationsRealtimeEventsProvider,
    OrdersRepositoryProvider,
    SettingsRepositoryProvider,
    SupplierRepositoryProvider,
    SupplierProductsRepositoryProvider,
    SupabaseClientProvider,
    CatalogStudioRepositoryProvider,
    ProductCatalogDirectoryProvider,
    CategoryDirectoryProvider,
    StoreSettingsDirectoryProvider,
    OrderMetricsDirectoryProvider,
    SupplierSyncDirectoryProvider {
    override fun newImageLoader(): ImageLoader {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val useLowMemoryProfile = activityManager.isLowRamDevice || BuildConfig.LOW_RAM_PROFILE

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (useLowMemoryProfile) 0.08 else 0.16)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .crossfade(false)
            .build()
    }

    override val productCatalogDirectory: ProductCatalogDirectory get() = catalogRepository
    override val categoryDirectory: CategoryDirectory get() = catalogRepository 
    override val storeSettingsDirectory: StoreSettingsDirectory get() = settingsRepository 
    override val orderMetricsDirectory: OrderMetricsDirectory get() = orderMetricsDataSource 
    override val supplierSyncDirectory: SupplierSyncDirectory get() = supplierRepository

    override val catalogStudioRepository: CatalogStudioRepository by lazy {
        SupabaseCatalogStudioRepository(supabaseClient)
    }

    override val supabaseClient: SupabaseClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SupabaseClient(applicationContext)
    }

    override val operationsRealtimeEvents: OperationsRealtimeEvents by lazy {
        object : OperationsRealtimeEvents {
            override val events = RealtimeTableEvents.events
        }
    }

    override val dashboardRealtimeEvents: DashboardRealtimeEvents by lazy {
        object : DashboardRealtimeEvents {
            override val events = RealtimeTableEvents.events
        }
    }

    private val dashboardDataSources: DashboardDataSources by lazy {
        object : DashboardDataSources {
            override fun readCachedOrders() = orderMetricsDataSource.readCachedOrders()
            override fun readCachedProducts() = catalogRepository.readCachedProducts()
            override suspend fun fetchOrders() = orderMetricsDataSource.fetchOrders()
            override suspend fun fetchProducts() = catalogRepository.fetchProducts()
            override suspend fun fetchSuppliers() = supplierRepository.fetchSuppliers()
            override suspend fun fetchUsers() = customerRepository.fetchUsers()
            override suspend fun fetchChats() = customerRepository.fetchChats()
            override suspend fun fetchExpenses() = financeRepository.fetchExpenses()
            override suspend fun fetchExpensesPage(offset: Int, limit: Int) = financeRepository.fetchExpensesPage(offset, limit)
            override suspend fun fetchActivityLogs() = operationsRepository.fetchLogs()
            override suspend fun fetchActivityLogsPage(offset: Int, limit: Int) = operationsRepository.fetchLogsPage(offset, limit)
            override suspend fun fetchFinancialSummary() = financeRepository.fetchDashboardFinancialSummary()
        }
    }

    override val dashboardRepository: DashboardRepository by lazy {
        FeatureDashboardRepository(dashboardDataSources)
    }

    override val authRepository: AuthRepository by lazy {
        SupabaseAuthRepository(supabaseClient)
    }

    override val inventoryRepository: InventoryRepository by lazy {
        SupabaseInventoryRepository(supabaseClient, catalogRepository)
    }

    override val productNotificationsRepository: ProductNotificationsRepository by lazy {
        SupabaseProductNotificationsRepository(supabaseClient)
    }

    override val categoryReviewRepository: CategoryReviewRepository by lazy {
        SupabaseCategoryReviewRepository(supabaseClient)
    }

    override val categoryAuditRepository: CategoryAuditRepository by lazy {
        SupabaseCategoryAuditRepository(supabaseClient)
    }

    override val categoryManagementRepository: CategoryManagementRepository by lazy {
        SupabaseCategoryManagementRepository(supabaseClient)
    }

    override val catalogRepository: CatalogRepository by lazy {
        SupabaseCatalogRepository(supabaseClient)
    }

    override val ownProductRepository: OwnProductRepository by lazy {
        SupabaseOwnProductRepository(supabaseClient)
    }

    override val supplierRepository: SupplierRepository by lazy {
        SupabaseSupplierRepository(supabaseClient)
    }

    override val supplierProductsRepository: SupplierProductsRepository by lazy {
        SupabaseSupplierProductsRepository(supabaseClient)
    }

    override val ordersRepository: OrdersRepository by lazy {
        SupabaseOrdersRepository(supabaseClient)
    }

    private val orderMetricsDataSource: SupabaseOrderMetricsDirectory by lazy {
        SupabaseOrderMetricsDirectory(supabaseClient)
    }

    override val financeRepository: FinanceRepository by lazy {
        SupabaseFinanceRepository(supabaseClient)
    }

    override val customerRepository: CustomerRepository by lazy {
        SupabaseCustomerRepository(supabaseClient)
    }

    override val settingsControlCenterRepository: SettingsControlCenterRepository by lazy {
        FeatureSettingsControlCenterRepository(orderMetricsDataSource, catalogRepository, customerRepository, operationsRepository, financeRepository)
    }

    override val settingsRepository: SettingsRepository by lazy {
        SupabaseSettingsRepository(supabaseClient)
    }

    override val operationsRepository: OperationsRepository by lazy {
        SupabaseOperationsRepository(supabaseClient)
    }

    override val marketingRepository: MarketingRepository by lazy {
        SupabaseMarketingRepository(supabaseClient, catalogRepository, settingsRepository)
    }

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)

        // Preserve the previous process crash so the next launch can expose its stack trace.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val report = buildString {
                    append("Thread: ").append(thread.name).append('\n')
                    append(Log.getStackTraceString(error))
                }
                getSharedPreferences("startup_diagnostics", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash_report", report)
                    .commit()
            }
            previousHandler?.uncaughtException(thread, error)
        }
    }
}
