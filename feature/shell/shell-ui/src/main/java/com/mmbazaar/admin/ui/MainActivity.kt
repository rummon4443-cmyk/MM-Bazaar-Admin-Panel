package com.mmbazaar.admin.ui

import android.content.Intent
import androidx.appcompat.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.util.Log
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.whenResumed
import com.google.android.material.snackbar.Snackbar
import com.mmbazaar.admin.feature.shell.R as ShellR
import com.mmbazaar.admin.presentation.R as CoreR
import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.feature.shell.databinding.ActivityMainBinding
import com.mmbazaar.admin.util.AdminUtils
import com.mmbazaar.admin.ui.dashboard.DashboardFragment
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.remote.SupabaseClientProvider
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.orders.OrdersHubFragment
import com.mmbazaar.admin.ui.orders.OrderDetailsFragment
import com.mmbazaar.admin.ui.orders.SupplierOrdersFragment
import com.mmbazaar.admin.ui.orders.CourierOrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment
import com.mmbazaar.admin.ui.ownproducts.OwnProductsFragment
import com.mmbazaar.admin.ui.products.ProductsHubFragment
import com.mmbazaar.admin.ui.products.ProductAiAuditFragment
import com.mmbazaar.admin.ui.products.ProductCategoryReviewFragment
import com.mmbazaar.admin.ui.products.ProductNotificationsFragment
import com.mmbazaar.admin.ui.products.ProductFormBottomSheet
import com.mmbazaar.admin.ui.products.ProductDetailsBottomSheet
import com.mmbazaar.admin.ui.products.CategoryManagementFragment
import com.mmbazaar.admin.ui.orders.RefundManagementFragment
import com.mmbazaar.admin.ui.marketing.MarketingManagementFragment
import com.mmbazaar.admin.ui.operations.OperationsListFragment
import com.mmbazaar.admin.ui.customers.CustomerListFragment
import com.mmbazaar.admin.ui.finance.FinanceFragment
import com.mmbazaar.admin.ui.supplier.SupplierListFragment
import com.mmbazaar.admin.ui.supplier.SupplierDashboardFragment
import com.mmbazaar.admin.ui.supplierproducts.SupplierProductsFragment
import com.mmbazaar.admin.ui.inventory.OwnInventoryFragment
import com.mmbazaar.admin.ui.sections.SectionsFragment
import com.mmbazaar.admin.ui.settings.SettingsFragment
import com.mmbazaar.admin.ui.settings.TogglesFragment
import com.mmbazaar.admin.ui.auth.AuthViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), AdminNavigator {
    override val adminDisplayName: String get() = viewModel.adminName.value
    override val adminRoleLabel: String get() = viewModel.adminRole.value.label
    override fun isSectionAllowed(key: String): Boolean = viewModel.isSectionAllowed(key)
    override fun showMessage(message: String, isError: Boolean) {
        if (::binding.isInitialized) AdminUtils.showFeedback(binding.root, message, isError)
    }

    private companion object {
        val CUSTOMER_SECTION_KEYS = setOf("users", "reviews", "chats")
    }

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AdminSessionViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var realtimeClient: SupabaseClient
    private var realtimeJob: Job? = null
    private var lastBackTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // LoginActivity performs the single server-side session and role verification.
        // MainActivity is internal (non-exported), so it can use the verified identity
        // passed by LoginActivity instead of repeating the same network requests.
        val verifiedName = intent.getStringExtra("ADMIN_NAME")?.trim()?.takeIf { it.isNotEmpty() }
        val roleKey = intent.getStringExtra("ADMIN_ROLE")?.trim()
        val verifiedRole = AdminRole.entries.firstOrNull { it.key == roleKey }

        if (verifiedName == null || verifiedRole == null) {
            Log.w("MMAdminStartup", "MainActivity opened without a verified admin identity; returning to login")
            startActivity(
                Intent().setClassName(packageName, "com.mmbazaar.admin.ui.LoginActivity").apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            finish()
            return
        }

        viewModel.adminName.value = verifiedName
        viewModel.adminRole.value = verifiedRole
        initializeMainUi()
    }

    private fun initializeMainUi() {
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        realtimeClient = (application as? SupabaseClientProvider)?.supabaseClient
            ?: throw IllegalStateException("Application did not provide the shared SupabaseClient")

        Log.i("MMAdminStartup", "MainActivity: verified session accepted; initializing admin UI")
        try {
            setupBottomNavCurvedShape()
        } catch (error: Exception) {
            Log.e("MMAdminStartup", "MainActivity view initialization failed", error)
            AdminUtils.showFeedback(binding.root, "অ্যাপ শুরু করা যায়নি: " + (error.localizedMessage ?: "unknown error"), true)
            finish()
            return
        }

        binding.bottomNavHost.navDashboardButton.setOnClickListener {
            binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_dash
        }
        binding.bottomNavHost.navProductsButton.setOnClickListener {
            binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_products
        }
        binding.bottomNavHost.navOrdersButton.setOnClickListener {
            binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_orders
        }
        binding.bottomNavHost.navSectionsButton.setOnClickListener {
            binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_sections
        }
        binding.bottomNavHost.navSettingsButton.setOnClickListener {
            binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_settings
        }
        // Select and open Dashboard before attaching the listener. NavigationBarView may
        // already have its first item selected from XML and would not emit a selection event.
        binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_dash
        updateCustomNavSelection(ShellR.id.nav_dash)
        navigateTo(DashboardFragment(), clearBackStack = true)
        Log.i("MMAdminStartup", "Initial Dashboard transaction requested")

        // Bottom navigation. The center floating capsule selects the Dashboard item.
        binding.bottomNavHost.bottomNav.setOnItemSelectedListener { item ->
            val requiredFeature = when (item.itemId) {
                ShellR.id.nav_orders -> "orders"
                ShellR.id.nav_products -> "products"
                ShellR.id.nav_settings -> "settings"
                else -> null
            }
            if (requiredFeature != null && !viewModel.isSectionAllowed(requiredFeature)) {
                AdminUtils.showFeedback(binding.root, "এই সেকশন ব্যবহারের অনুমতি আপনার নেই", true)
                return@setOnItemSelectedListener false
            }
            updateCustomNavSelection(item.itemId)
            val destination = when (item.itemId) {
                ShellR.id.nav_dash -> DashboardFragment()
                ShellR.id.nav_orders -> OrdersHubFragment()
                ShellR.id.nav_products -> ProductsHubFragment()
                ShellR.id.nav_sections -> SectionsFragment()
                ShellR.id.nav_settings -> SettingsFragment()
                else -> return@setOnItemSelectedListener false
            }
            navigateTo(destination, clearBackStack = true)
            true
        }
        // Global toast/snackbar
        lifecycleScope.launch {
            viewModel.toastEvent.collect { (msg, isErr) ->
                AdminUtils.showFeedback(binding.root, msg, isErr)
            }
        }

        // Back press
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else if (binding.bottomNavHost.bottomNav.selectedItemId != ShellR.id.nav_dash) {
                    binding.bottomNavHost.bottomNav.selectedItemId = ShellR.id.nav_dash
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackTime < 2000) finish()
                    else {
                        lastBackTime = now
                        AdminUtils.showFeedback(binding.root, "বের হতে আবার ব্যাক চাপুন")
                    }
                }
            }
        })
    }

    private fun startRealtimeConnection() {
        if (realtimeJob?.isActive == true) return
        realtimeJob = lifecycleScope.launch {
            var retryDelayMs = 1_000L
            var hasReportedFailure = false
            while (isActive) {
                try {
                    realtimeClient.connectRealtime(
                        scope = lifecycleScope,
                        onTableEvent = { /* Feature ViewModels observe RealtimeTableEvents. */ },
                        onConnectionState = { connected ->
                            if (connected) {
                                retryDelayMs = 1_000L
                                hasReportedFailure = false
                                Log.i("MMAdminRealtime", "Realtime connection established")
                            } else {
                                Log.w("MMAdminRealtime", "Realtime connection closed")
                            }
                        }
                    )
                    if (isActive) {
                        Log.w("MMAdminRealtime", "Realtime disconnected; reconnecting")
                        delay(retryDelayMs)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e("MMAdminRealtime", "Realtime connection attempt failed", error)
                    if (!hasReportedFailure) {
                        hasReportedFailure = true
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) {
                                showMessage("লাইভ আপডেট সংযোগে সমস্যা হচ্ছে; আবার চেষ্টা করা হচ্ছে", true)
                            }
                        }
                    }
                    if (isActive) delay(retryDelayMs)
                }
                retryDelayMs = (retryDelayMs * 2L).coerceAtMost(30_000L)
            }
        }
    }

    private fun updateCustomNavSelection(selectedId: Int) {
        val gold = android.graphics.Color.parseColor("#FFD8C8FF")
        val white = android.graphics.Color.WHITE
        binding.bottomNavHost.navProductsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == ShellR.id.nav_products) gold else white)
        binding.bottomNavHost.navProductsLabel.setTextColor(if (selectedId == ShellR.id.nav_products) gold else white)
        binding.bottomNavHost.navOrdersIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == ShellR.id.nav_orders) gold else white)
        binding.bottomNavHost.navOrdersLabel.setTextColor(if (selectedId == ShellR.id.nav_orders) gold else white)
        binding.bottomNavHost.navSectionsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == ShellR.id.nav_sections) gold else white)
        binding.bottomNavHost.navSectionsLabel.setTextColor(if (selectedId == ShellR.id.nav_sections) gold else white)
        binding.bottomNavHost.navSettingsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == ShellR.id.nav_settings) gold else white)
        binding.bottomNavHost.navSettingsLabel.setTextColor(if (selectedId == ShellR.id.nav_settings) gold else white)
    }

    private fun setupBottomNavCurvedShape() {
        binding.bottomNavHost.bottomNav.setItemActiveIndicatorEnabled(false)
        val density = resources.displayMetrics.density
        val cornerRadiusPx = 26f * density
        val centerBumpHeightPx = 30f * density
        val centerBumpHalfWidthPx = 58f * density

        val navDrawable = CurvedBottomNavDrawable(
            fillColor = android.graphics.Color.parseColor("#FF3B1D9E"),
            cornerRadiusPx = cornerRadiusPx,
            centerBumpHeightPx = centerBumpHeightPx,
            centerBumpHalfWidthPx = centerBumpHalfWidthPx,
            borderColor = android.graphics.Color.parseColor("#66FFFFFF"),
            borderWidthPx = 1.2f * density
        )
binding.bottomNavHost.navSurface.background = navDrawable

        binding.bottomNavHost.navSurface.post {
            binding.bottomNavHost.navSurface.clipChildren = false
            binding.bottomNavHost.navSurface.clipToPadding = false
        }
    }

    private fun navigateTo(
        fragment: androidx.fragment.app.Fragment,
        backStackName: String? = null,
        clearBackStack: Boolean = false
    ) {
        if (isFinishing || isDestroyed) return
        val fragmentManager = supportFragmentManager
        if (fragmentManager.isStateSaved) {
            lifecycleScope.launch {
                lifecycle.whenResumed {
                    navigateTo(fragment, backStackName, clearBackStack)
                }
            }
            return
        }

        try {
            if (clearBackStack) {
                fragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
            fragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .replace(ShellR.id.fragmentContainer, fragment)
                .apply { if (backStackName != null) addToBackStack(backStackName) }
                .commit()
        } catch (error: IllegalStateException) {
            Log.w("MMAdminNavigation", "Navigation deferred because FragmentManager state changed", error)
            lifecycleScope.launch {
                lifecycle.whenResumed {
                    navigateTo(fragment, backStackName, clearBackStack)
                }
            }
        } catch (error: Exception) {
            Log.e("MMAdminNavigation", "Unable to open ${fragment::class.java.simpleName}", error)
            if (::binding.isInitialized) {
                AdminUtils.showFeedback(
                    binding.root,
                    "পেজ খুলতে সমস্যা হয়েছে: ${error.localizedMessage ?: "unknown error"}",
                    true
                )
            }
        }
    }

    override fun openOrders(backStackName: String) {
        if (!viewModel.isSectionAllowed("orders")) return
        navigateTo(OrdersFragment.newInstance(), backStackName)
    }

    override fun openOrderDetails(orderId: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("orders")) return
        navigateTo(OrderDetailsFragment.newInstance(orderId), backStackName)
    }

    override fun openOrderWorkflow(workflow: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("orders")) return
        val destination = when (workflow) {
            "suppliers" -> SupplierOrdersFragment()
            "courier" -> CourierOrdersFragment()
            else -> return
        }
        navigateTo(destination, backStackName)
    }

    override fun openOrdersWithFilter(status: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("orders")) return
        navigateTo(OrdersFragment.newInstance(status), backStackName)
    }

    override fun openOrdersSearch(query: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("orders")) return
        navigateTo(OrdersFragment.newInstance("all", query), backStackName)
    }

    override fun openProductsSearch(query: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        if (!viewModel.isSectionAllowed("ownproducts") && !viewModel.isSectionAllowed("dropship")) {
            showMessage("পণ্য ব্যবস্থাপনার অনুমতি আপনার নেই", true)
            return
        }
        val destinations = buildList {
            if (viewModel.isSectionAllowed("ownproducts")) add("নিজস্ব পণ্য" to true)
            if (viewModel.isSectionAllowed("dropship")) add("সাপ্লায়ার পণ্য" to false)
        }
        AlertDialog.Builder(this)
            .setTitle("কোন পণ্যে খুঁজবেন?")
            .setItems(destinations.map { it.first }.toTypedArray()) { _, selected ->
                if (destinations.getOrNull(selected)?.second == true) {
                    openOwnProducts(backStackName, query)
                } else {
                    openSupplierProducts(backStackName, query)
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    override fun openProducts(backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        navigateTo(ProductsHubFragment(), backStackName)
    }

    override fun openProductList(backStackName: String, filter: String?) {
        if (!viewModel.isSectionAllowed("products")) return
        navigateTo(ProductsFragment.newInstance(false, initialFilter = filter), backStackName)
    }

    override fun openProductCreate(backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        ProductFormBottomSheet.newInstance(null, false).show(supportFragmentManager, "prodForm")
    }

    override fun openProductEdit(productId: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        ProductFormBottomSheet.newInstance(productId, false).show(supportFragmentManager, "prodForm")
    }

    override fun openProductDetails(productId: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        ProductDetailsBottomSheet.newInstance(productId).show(supportFragmentManager, "productDetails")
    }

    override fun openProductTool(tool: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("products")) return
        val destination = when (tool) {
            "ai-audit" -> ProductAiAuditFragment()
            "category-review" -> ProductCategoryReviewFragment()
            "notifications" -> ProductNotificationsFragment()
            else -> return
        }
        navigateTo(destination, backStackName)
    }

    override fun openOwnProducts(backStackName: String, query: String?) {
        if (!viewModel.isSectionAllowed("ownproducts")) return
        navigateTo(OwnProductsFragment.newInstance(query), backStackName)
    }

    override fun openSupplierProducts(backStackName: String, query: String?) {
        if (!viewModel.isSectionAllowed("dropship")) return
        navigateTo(SupplierProductsFragment.newInstance(query), backStackName)
    }

    override fun openSupplierDashboard(supplierId: String, backStackName: String) {
        if (!viewModel.isSectionAllowed("dropship")) return
        navigateTo(SupplierDashboardFragment.newInstance(supplierId), backStackName)
    }

    override fun openFinance(backStackName: String) {
        if (!viewModel.isSectionAllowed("finance")) return
        navigateTo(FinanceFragment(), backStackName)
    }

    override fun openManagement(key: String, backStackName: String) {
        if (!viewModel.isSectionAllowed(key)) return
        val destination = when {
            key in CUSTOMER_SECTION_KEYS -> CustomerListFragment.newInstance(key)
            key == "dropship" -> SupplierListFragment()
            key == "staff" || key == "activity" -> OperationsListFragment.newInstance(key)
            else -> return
        }
        navigateTo(destination, backStackName)
    }

    override fun openSection(key: String) {
        if (key == "catalogstudio") {
            if (!viewModel.isSectionAllowed("products")) return
            runCatching {
                startActivity(Intent().setClassName(this, "com.mmbazaar.admin.catalogstudio.CatalogStudioActivity"))
            }.onFailure { showMessage("ক্যাটালগ স্টুডিও চালু করা যায়নি: " + (it.message ?: "অজানা সমস্যা"), true) }
            return
        }
        if (!viewModel.isSectionAllowed(key)) return
        when (key) {
            "orders" -> openOrders("section-orders")
            "products" -> openProducts("section-products")
            "categories" -> openLocalSection(CategoryManagementFragment(), key)
            "refunds" -> openLocalSection(RefundManagementFragment(), key)
            "banners", "ads", "coupons", "bundles" -> openLocalSection(MarketingManagementFragment.newInstance(key), key)
            "ownproducts" -> openLocalSection(OwnInventoryFragment(), key)
            "settings" -> openLocalSection(SettingsFragment(), key)
            "toggles" -> openLocalSection(TogglesFragment(), key)
            else -> openManagement(key, "section-$key")
        }
    }

    private fun openLocalSection(fragment: androidx.fragment.app.Fragment, key: String) {
        if (!viewModel.isSectionAllowed(key)) return
        navigateTo(fragment, "section-$key")
    }

    override fun openMessages() {
        openManagement("chats", "messages")
    }

    override fun onStart() {
        super.onStart()
        if (::realtimeClient.isInitialized && !isFinishing) startRealtimeConnection()
    }

    override fun onStop() {
        realtimeJob?.cancel()
        realtimeJob = null
        if (::realtimeClient.isInitialized) realtimeClient.disconnectRealtime()
        super.onStop()
    }

    override fun onDestroy() {
        if (::realtimeClient.isInitialized) realtimeClient.disconnectRealtime()
        super.onDestroy()
    }

    override fun doLogout() {
        if (isFinishing || isDestroyed) return
        lifecycleScope.launch {
            runCatching { authViewModel.signOut() }
                .onFailure { Log.e("MMAdminLogout", "Remote/local sign-out reported an error", it) }
            startActivity(
                Intent().setClassName(packageName, "com.mmbazaar.admin.ui.LoginActivity").apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            finish()
        }
    }
}
