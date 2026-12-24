
package com.mmbazaar.admin.ui.products

import com.mmbazaar.admin.ui.AdminToast
import com.google.android.material.button.MaterialButton
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.PopupMenu
import android.content.Intent
import android.content.res.ColorStateList
import android.app.AlertDialog
import android.widget.ScrollView
import android.view.WindowManager
import android.graphics.drawable.GradientDrawable
import android.graphics.Typeface
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.admin.feature.catalog.R as CatalogR
import com.mmbazaar.admin.presentation.R as CoreR
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.feature.catalog.databinding.FragmentProductsBinding
import com.mmbazaar.admin.feature.catalog.databinding.ItemProductBinding
import com.mmbazaar.admin.domain.catalog.ProductFilter
import com.mmbazaar.admin.util.AdminUtils
import com.mmbazaar.admin.ui.media.ImageViewer
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class ProductsFragment : Fragment(CatalogR.layout.fragment_products) {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private val catalogViewModel: CatalogViewModel by activityViewModels()
    private var categoryAuditJob: Job? = null
    private var pendingCategoryReviewCount: Int = 0
    // The product grid lives inside a NestedScrollView. Render in small batches so
    // RecyclerView does not bind every product and start hundreds of image requests at once.
    private var visibleProductItems: List<Product> = emptyList()
    private var displayedProductLimit: Int = 30
    private var productBatchSize: Int = 30

    companion object {
        fun newInstance(onlyOwn: Boolean, openCreate: Boolean = false, initialFilter: ProductFilter = ProductFilter.ALL) = ProductsFragment().apply {
            arguments = Bundle().apply {
                putBoolean("OWN", onlyOwn)
                putBoolean("OPEN_CREATE", openCreate)
                putString("INITIAL_FILTER", initialFilter.name)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        _binding = FragmentProductsBinding.bind(view)

        val activityManager = requireContext().getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val isLowRamDevice = activityManager.isLowRamDevice
        productBatchSize = if (isLowRamDevice) 15 else 30
        displayedProductLimit = productBatchSize

        val onlyOwn = arguments?.getBoolean("OWN") ?: false
        val openCreate = arguments?.getBoolean("OPEN_CREATE") ?: false
        val initialFilter = arguments?.getString("INITIAL_FILTER")?.let { runCatching { ProductFilter.valueOf(it) }.getOrNull() } ?: ProductFilter.ALL

        if (onlyOwn) {
            binding.tvProdHeader.text = "MM Bazaar Admin"
            binding.btnBackProducts.visibility = View.VISIBLE
            binding.btnBackProducts.setOnClickListener { parentFragmentManager.popBackStack() }
            binding.chipGroupProdFilter.visibility = View.GONE
            binding.btnCategoryAiAudit.visibility = View.GONE
            binding.etProdSearch.hint = "নিজস্ব পণ্যে খুঁজুন..."
            binding.btnAddProduct.text = "+ নতুন নিজস্ব পণ্য"
            binding.btnOpenCatalogStudio.text = "ক্যাটালগ স্টুডিও"
            catalogViewModel.productFilter.value = ProductFilter.OWN
        } else {
            binding.btnBackProducts.visibility = View.GONE
            binding.chipGroupProdFilter.visibility = View.VISIBLE
            binding.btnCategoryAiAudit.visibility = View.VISIBLE
            catalogViewModel.productFilter.value = initialFilter
            when (initialFilter) {
                ProductFilter.LOW_STOCK -> binding.chipLowStock.isChecked = true
                ProductFilter.OUT_OF_STOCK -> binding.chipOut.isChecked = true
                ProductFilter.OWN -> binding.chipOwn.isChecked = true
                else -> binding.chipAll.isChecked = true
            }
        }
        binding.btnCategoryAiAudit.visibility = View.GONE
        binding.btnOpenCatalogStudio.visibility = View.GONE
        binding.btnProductNotifications.visibility = View.GONE

        val adapter = ProductAdapter(
            onStockChange = { product, delta ->
                catalogViewModel.runTask("স্টক আপডেট হয়েছে", "products") {
                    catalogViewModel.adjustSimpleStock(
                        product.id,
                        product.stock,
                        delta
                    )
                }
            },

            onEdit = { product ->
                ProductFormBottomSheet
                    .newInstance(product.id, onlyOwn)
                    .show(parentFragmentManager, "prodForm")
            },

            onDelete = { product ->
                val dialog = AlertDialog.Builder(requireContext())
                    .setTitle("প্রোডাক্ট ডিলিট?")
                    .setMessage(
                        "'${product.title}' এবং এর সব রিভিউ ডিলিট হবে। এই কাজটি ফিরিয়ে আনা যাবে না।"
                    )
                    .setPositiveButton("ডিলিট") { _, _ ->
                        catalogViewModel.runTask(
                            "প্রোডাক্ট ডিলিট হয়েছে",
                            "products"
                        ) {
                            catalogViewModel.deleteProduct(product.id)
                        }
                    }
                    .setNegativeButton("বাতিল", null)
                    .create()
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setTextColor(Color.rgb(180, 55, 55))
                }
                dialog.show()
            },

            onImageClick = { product ->
                ImageViewer(requireContext()).show(
                    product.image_url.ifBlank {
                        "https://via.placeholder.com/150"
                    }
                )
            },
            sourceForProduct = catalogViewModel::productSource,
            sourceLabelForProduct = { product ->
                when (catalogViewModel.productSource(product)) {
                    CatalogProductSource.OWN -> "MM BAZAAR প্রোডাক্ট"
                    CatalogProductSource.SUPPLIER, CatalogProductSource.SYNCED -> {
                        val supplierName = catalogViewModel.suppliers.value
                            .firstOrNull { it.id == product.supplier_id }?.name
                            ?.trim().orEmpty()
                        if (supplierName.isNotBlank()) "$supplierName প্রোডাক্ট"
                        else "সাপ্লায়ার প্রোডাক্ট"
                    }
                }
            },
            onDetails = { product -> ProductDetailsBottomSheet.newInstance(product.id).show(parentFragmentManager, "productDetails") }
        )

        val gridColumns = 2
        binding.rvProducts.layoutManager = GridLayoutManager(requireContext(), gridColumns)
        binding.rvProducts.setHasFixedSize(false)
        // Keep a small recycled-view cache. The product list can be large and each row
        // contains a remote image; an unbounded cache can exhaust the device heap.
        binding.rvProducts.setItemViewCacheSize(if (isLowRamDevice) 2 else 6)
        binding.rvProducts.recycledViewPool.setMaxRecycledViews(0, if (isLowRamDevice) 4 else 12)
        binding.rvProducts.isNestedScrollingEnabled = false

        binding.rvProducts.adapter = adapter
        binding.scrollProductsContent.setOnScrollChangeListener { scrollView: androidx.core.widget.NestedScrollView, _, scrollY, _, _ ->
            val content = scrollView.getChildAt(0) ?: return@setOnScrollChangeListener
            val prefetchDistance = (360 * resources.displayMetrics.density).toInt()
            val reachedLoadThreshold = scrollY + scrollView.height >= content.height - prefetchDistance
            if (reachedLoadThreshold && displayedProductLimit < visibleProductItems.size) {
                displayedProductLimit = minOf(displayedProductLimit + productBatchSize, visibleProductItems.size)
                adapter.submitList(visibleProductItems.take(displayedProductLimit))
            }
        }

        catalogViewModel.refreshCatalogData()
        viewLifecycleOwner.lifecycleScope.launch {
            catalogViewModel.toastEvent.collect { (message, isError) ->
                val currentBinding = _binding ?: return@collect
                AdminToast.show(currentBinding.root, message, isError)
            }
        }

        binding.swipeRefreshProd.setOnRefreshListener {
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { catalogViewModel.refreshCatalogTable("products").join() }
                    .onSuccess { catalogViewModel.showMsg("পণ্য তালিকা আপডেট হয়েছে", false) }
                    .onFailure { catalogViewModel.showMsg("পণ্য রিফ্রেশ হয়নি: ${it.message}", true) }
                _binding?.swipeRefreshProd?.isRefreshing = false
            }
        }

        binding.btnAddProduct.setOnClickListener {
            ProductFormBottomSheet
                .newInstance(null, onlyOwn)
                .show(parentFragmentManager, "prodForm")
        }

        binding.btnCategoryAiAudit.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("সব পণ্যের ছবি দিয়ে AI ক্যাটাগরি যাচাই")
                .setMessage("এটি বর্তমানে থাকা পণ্যগুলোকে ৫টি করে ব্যাচে যাচাই করবে। প্রতিটি পণ্যের জন্য আলাদা image-only ও text-only AI পরীক্ষা হবে। নিশ্চিত মিল না পেলে পণ্যটি ভুল ক্যাটাগরিতে না রেখে Admin review-তে পাঠানো হবে। স্ক্রিন খোলা রাখুন। Gemini API quota/billing প্রযোজ্য হতে পারে। প্রথমে Supabase Edge Function secret হিসেবে GEMINI_API_KEY যোগ করুন।")
                .setPositiveButton("সম্পূর্ণ অডিট শুরু") { _, _ -> runFullCategoryAiAudit() }
                .setNegativeButton("বাতিল", null)
                .show()
        }

        binding.btnOpenCatalogStudio.setOnClickListener {
            runCatching {
                requireContext().startActivity(
                    Intent().setClassName(requireContext(), "com.mmbazaar.admin.catalogstudio.CatalogStudioActivity")
                )
            }.onFailure {
                AdminToast.show(binding.root, "Catalog Studio চালু করা যায়নি: ${it.message}", true)
            }
        }

        binding.etProdSearch.setText(
            catalogViewModel.productSearchQuery.value
        )

        binding.etProdSearch.doAfterTextChanged {
            catalogViewModel.productSearchQuery.value =
                it?.toString().orEmpty()
        }

        binding.btnMoreProducts.setOnClickListener { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                menu.add("Refresh products").setOnMenuItemClickListener {
                    catalogViewModel.refreshCatalogTable("products")
                    true
                }
            }.show()
        }

        binding.btnProductNotifications.setOnClickListener {
            showProductNotifications()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            pendingCategoryReviewCount = runCatching {
                catalogViewModel.fetchCategoryReviews().size
            }.getOrDefault(0)

            // The network request may finish while this Fragment's view is being destroyed.
            if (_binding == null) return@launch
            updateProductNotificationBadge()
        }

        binding.btnProductFilter.setOnClickListener { anchor ->
            PopupMenu(requireContext(), anchor).apply {
                menu.add("All products").setOnMenuItemClickListener { binding.chipAll.isChecked = true; true }
                menu.add("In stock").setOnMenuItemClickListener { binding.chipInStock.isChecked = true; true }
                menu.add("Low stock").setOnMenuItemClickListener { binding.chipLowStock.isChecked = true; true }
                menu.add("Out of stock").setOnMenuItemClickListener { binding.chipOut.isChecked = true; true }
            }.show()
        }

        fun styleStatusChips(selectedId: Int) {
            val chipStyles = listOf(
                binding.chipAll to (Color.rgb(234, 241, 255) to Color.rgb(49, 89, 145)),
                binding.chipInStock to (Color.rgb(229, 245, 238) to Color.rgb(19, 122, 85)),
                binding.chipLowStock to (Color.rgb(255, 243, 223) to Color.rgb(165, 104, 16)),
                binding.chipOut to (Color.rgb(252, 234, 236) to Color.rgb(180, 35, 58))
            )
            chipStyles.forEach { (chip, palette) ->
                val selected = chip.id == selectedId
                chip.chipBackgroundColor = ColorStateList.valueOf(
                    if (selected) Color.rgb(11, 59, 130) else palette.first
                )
                chip.setTextColor(
                    if (selected) Color.WHITE else palette.second
                )
            }
        }

        binding.chipGroupProdFilter.setOnCheckedStateChangeListener { _, ids ->
            val selectedId = ids.firstOrNull() ?: CatalogR.id.chipAll
            styleStatusChips(selectedId)
            catalogViewModel.productFilter.value = when (selectedId) {
                CatalogR.id.chipLowStock -> ProductFilter.LOW_STOCK
                CatalogR.id.chipOut -> ProductFilter.OUT_OF_STOCK
                CatalogR.id.chipOwn -> ProductFilter.OWN
                else -> ProductFilter.ALL
            }
        }
        styleStatusChips(binding.chipGroupProdFilter.checkedChipId)

        var lastRenderedQuery = catalogViewModel.productSearchQuery.value
        var lastRenderedFilter = catalogViewModel.productFilter.value
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                catalogViewModel.filteredProducts.collect { products ->
                    // Never access the non-null binding delegate from a flow callback:
                    // a callback can race with onDestroyView().
                    val currentBinding = _binding ?: return@collect
                    val allProducts = catalogViewModel.products.value
                    val inStockCount = allProducts.count { it.stock > 10 }
                    val lowStockCount = allProducts.count { it.stock in 1..10 }
                    val outStockCount = allProducts.count { it.stock <= 0 }
                    updateProductNotificationBadge(lowStockCount, outStockCount)
                    currentBinding.chipAll.text = "All (${allProducts.size})"
                    currentBinding.chipInStock.text = "✓ In Stock (${inStockCount})"
                    currentBinding.chipLowStock.text = "⚠ Low Stock (${lowStockCount})"
                    currentBinding.chipOut.text = "⊗ Out of Stock (${outStockCount})"
                    currentBinding.tvMetricTotal.text = allProducts.size.toString()
                    currentBinding.tvMetricStock.text = inStockCount.toString()
                    currentBinding.tvMetricLow.text = lowStockCount.toString()
                    currentBinding.tvMetricSales.text = "—"
                    val selectedId = currentBinding.chipGroupProdFilter.checkedChipId
                    val visibleProducts = when (selectedId) {
                        CatalogR.id.chipInStock -> products.filter { it.stock > 10 }
                        CatalogR.id.chipLowStock -> products.filter { it.stock in 1..10 }
                        else -> products
                    }
                    val currentQuery = catalogViewModel.productSearchQuery.value
                    val currentFilter = catalogViewModel.productFilter.value
                    if (currentQuery != lastRenderedQuery || currentFilter != lastRenderedFilter) {
                        displayedProductLimit = productBatchSize
                        lastRenderedQuery = currentQuery
                        lastRenderedFilter = currentFilter
                    }
                    visibleProductItems = visibleProducts
                    adapter.submitList(visibleProducts.take(displayedProductLimit))
                    currentBinding.tvProductsCount.text = "Products (${visibleProducts.size})"
                    currentBinding.tvProductsEmpty.visibility = if (visibleProducts.isEmpty()) View.VISIBLE else View.GONE
                    currentBinding.rvProducts.visibility = if (visibleProducts.isEmpty()) View.GONE else View.VISIBLE
                    currentBinding.tvProductsEmpty.text = when {
                        catalogViewModel.productSearchQuery.value.isNotBlank() -> "No products match your search"
                        onlyOwn -> "No own products have been added yet"
                        else -> "No products found"
                    }
                }
            }
        }
        if (openCreate) {
            binding.root.post {
                if (_binding != null && isAdded) {
                    ProductFormBottomSheet.newInstance(null, onlyOwn).show(parentFragmentManager, "prodForm")
                }
            }
        }
    }



    private fun runFullCategoryAiAudit() {
        binding.btnCategoryAiAudit.isEnabled = false
        binding.btnCategoryAiAudit.text = "সম্পূর্ণ AI অডিট চলছে..."
        val progress = AlertDialog.Builder(requireContext())
            .setTitle("ছবি ও লেখা মিলিয়ে ক্যাটাগরি যাচাই")
            .setMessage("অডিট শুরু হচ্ছে...")
            .setCancelable(false)
            .setNegativeButton("থামান") { _, _ -> categoryAuditJob?.cancel() }
            .create()
        progress.show()

        categoryAuditJob = viewLifecycleOwner.lifecycleScope.launch {
            var total = 0
            var verified = 0
            var review = 0
            var failed = 0
            var remaining = Int.MAX_VALUE
            try {
                while (remaining > 0) {
                    val result = catalogViewModel.runCategoryVisionBatch(5)
                    val processed = result["processed"]?.jsonPrimitive?.intOrNull ?: 0
                    verified += result["verified"]?.jsonPrimitive?.intOrNull ?: 0
                    review += result["needs_review"]?.jsonPrimitive?.intOrNull ?: 0
                    failed += result["failed"]?.jsonPrimitive?.intOrNull ?: 0
                    remaining = result["remaining"]?.jsonPrimitive?.intOrNull ?: 0
                    total += processed
                    if (processed == 0) break
                    progress.setMessage(
                        "যাচাই হয়েছে: $total\nসঠিকভাবে মিলেছে: $verified\nAdmin review: $review\nব্যর্থ: $failed\nবাকি: $remaining\n\nচলমান রাখুন, স্ক্রিন বন্ধ করবেন না।"
                    )
                }
                catalogViewModel.refreshCatalogData()
                progress.dismiss()
                AlertDialog.Builder(requireContext())
                    .setTitle("ক্যাটাগরি অডিটের বর্তমান ফলাফল")
                    .setMessage("মোট যাচাই: $total\nনিশ্চিত ক্যাটাগরি: $verified\nAdmin review: $review\nব্যর্থ: $failed\nএখনো বাকি: $remaining\n\nঅনিশ্চিত পণ্যগুলো Admin-এর ক্যাটাগরি রিভিউ তালিকায় আছে।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            } catch (error: Exception) {
                progress.dismiss()
                if (error !is CancellationException) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("AI অডিট থেমে গেছে")
                        .setMessage(error.message ?: "অজানা সমস্যা")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                }
            } finally {
                categoryAuditJob = null
                if (_binding != null) {
                    binding.btnCategoryAiAudit.isEnabled = true
                    binding.btnCategoryAiAudit.text = "🖼️ সব পণ্যের AI ক্যাটাগরি যাচাই"
                }
            }
        }
    }

    private fun updateProductNotificationBadge(
        lowStockCount: Int = catalogViewModel.products.value.count { it.stock in 1..10 },
        outStockCount: Int = catalogViewModel.products.value.count { it.stock <= 0 }
    ) {
        // This method is also called after suspend operations. The view can be gone
        // even while the Fragment instance is still alive.
        val currentBinding = _binding ?: return
        val total = lowStockCount + outStockCount + pendingCategoryReviewCount
        currentBinding.tvProductNotificationBadge.apply {
            visibility = if (total > 0) View.VISIBLE else View.GONE
            text = if (total > 99) "99+" else total.toString()
            contentDescription = "${total}টি প্রোডাক্ট নোটিফিকেশন"
        }
    }

    private fun showProductNotifications() {
        viewLifecycleOwner.lifecycleScope.launch {
            val allProducts = catalogViewModel.products.value
            val lowStockCount = allProducts.count { it.stock in 1..10 }
            val outStockCount = allProducts.count { it.stock <= 0 }
            pendingCategoryReviewCount = runCatching {
                catalogViewModel.fetchCategoryReviews().size
            }.getOrDefault(pendingCategoryReviewCount)
            updateProductNotificationBadge(lowStockCount, outStockCount)

            val labels = mutableListOf<String>()
            val actions = mutableListOf<() -> Unit>()

            if (lowStockCount > 0) {
                labels += "কম স্টক: ${lowStockCount}টি পণ্য"
                actions += {
                    binding.chipLowStock.isChecked = true
                    binding.scrollProductsContent.post {
                        binding.scrollProductsContent.smoothScrollTo(
                            0, binding.tvProductsCount.top
                        )
                    }
                }
            }
            if (outStockCount > 0) {
                labels += "স্টক শেষ: ${outStockCount}টি পণ্য"
                actions += {
                    binding.chipOut.isChecked = true
                    binding.scrollProductsContent.post {
                        binding.scrollProductsContent.smoothScrollTo(
                            0, binding.tvProductsCount.top
                        )
                    }
                }
            }
            if (pendingCategoryReviewCount > 0) {
                labels += "ক্যাটাগরি রিভিউ: ${pendingCategoryReviewCount}টি পণ্য"
                actions += { showCategoryReviewQueue() }
            }

            if (!isAdded) return@launch
            if (labels.isEmpty()) {
                AlertDialog.Builder(requireContext())
                    .setTitle("প্রোডাক্ট নোটিফিকেশন")
                    .setMessage("এই মুহূর্তে কোনো প্রোডাক্ট নোটিফিকেশন নেই।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
                return@launch
            }

            AlertDialog.Builder(requireContext())
                .setTitle("প্রোডাক্ট নোটিফিকেশন")
                .setItems(labels.toTypedArray()) { _, which ->
                    actions.getOrNull(which)?.invoke()
                }
                .setNegativeButton("বন্ধ", null)
                .show()
        }
    }

    private fun showCategoryReviewQueue() {
        viewLifecycleOwner.lifecycleScope.launch {
            val reviews = runCatching { catalogViewModel.fetchCategoryReviews() }.getOrElse {
                catalogViewModel.showMsg("ক্যাটাগরি রিভিউ লোড হয়নি: ${it.message}", true)
                return@launch
            }
            val categories = catalogViewModel.categories.value.filter { it.is_active }
            if (reviews.isEmpty()) {
                pendingCategoryReviewCount = 0
                updateProductNotificationBadge()
                AlertDialog.Builder(requireContext()).setTitle("ক্যাটাগরি রিভিউ")
                    .setMessage("এখন কোনো অনিশ্চিত ক্যাটাগরির পণ্য নেই।")
                    .setPositiveButton("ঠিক আছে", null).show()
                return@launch
            }
            if (categories.isEmpty()) {
                catalogViewModel.showMsg("আগে সক্রিয় ক্যাটাগরি তৈরি করুন", true)
                return@launch
            }
            val productsById = catalogViewModel.products.value.associateBy { it.id }
            fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
            fun cardBg() = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(230, 235, 242))
            }

            fun showReview(index: Int) {
                if (!isAdded || _binding == null) return
                if (index >= reviews.size) {
                    pendingCategoryReviewCount = 0
                    updateProductNotificationBadge()
                    AlertDialog.Builder(requireContext()).setTitle("রিভিউ সম্পন্ন")
                        .setMessage("${reviews.size}টি পণ্যের ক্যাটাগরি রিভিউ শেষ হয়েছে।")
                        .setPositiveButton("ঠিক আছে", null).show()
                    return
                }
                val review = reviews[index]
                val product = productsById[review.product_id]
                val title = product?.title?.ifBlank { "নাম পাওয়া যায়নি" } ?: "পণ্য পাওয়া যায়নি"
                val confidence = ((review.confidence ?: 0.0) * 100).toInt().coerceIn(0, 100)
                val previous = categories.firstOrNull { it.id == review.previous_category_id }?.name ?: "নির্ধারিত ছিল না"
                val suggested = categories.firstOrNull { it.id == review.suggested_category_id }
                val imageUrl = product?.image_url?.takeIf { it.isNotBlank() }
                    ?: product?.image_gallery?.firstOrNull()?.takeIf { it.isNotBlank() }

                val dialog = Dialog(requireContext())
                val page = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.rgb(246, 248, 251))
                }
                val header = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(12), dp(18), dp(12)); setBackgroundColor(Color.WHITE)
                }
                val back = TextView(requireContext()).apply {
                    text = "‹"; textSize = 34f; gravity = Gravity.CENTER
                    setTextColor(Color.rgb(30, 41, 59)); setOnClickListener { dialog.dismiss() }
                }
                header.addView(back, LinearLayout.LayoutParams(dp(42), dp(46)))
                val heading = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
                heading.addView(TextView(requireContext()).apply {
                    text = "ক্যাটাগরি রিভিউ"; textSize = 19f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(25, 37, 54))
                })
                heading.addView(TextView(requireContext()).apply {
                    text = "পণ্যের সঠিক বিভাগ নিশ্চিত করুন"; textSize = 12f
                    setTextColor(Color.rgb(112, 123, 139))
                })
                header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
                header.addView(TextView(requireContext()).apply {
                    text = "${index + 1}/${reviews.size}"; textSize = 12f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(24, 91, 165))
                    setPadding(dp(11), dp(7), dp(11), dp(7))
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(232, 241, 255)); cornerRadius = dp(20).toFloat()
                    }
                })
                page.addView(header)

                val track = android.widget.FrameLayout(requireContext()).apply {
                    setBackgroundColor(Color.rgb(228, 234, 242))
                }
                track.addView(View(requireContext()).apply {
                    setBackgroundColor(Color.rgb(23, 102, 190))
                }, android.widget.FrameLayout.LayoutParams(
                    (resources.displayMetrics.widthPixels * (index + 1) / reviews.size).coerceAtLeast(dp(3)), dp(4)
                ))
                page.addView(track, LinearLayout.LayoutParams(-1, dp(4)))

                val scroll = ScrollView(requireContext())
                val body = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(18), dp(18), dp(18), dp(24))
                }
                val summary = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(15))
                    background = cardBg()
                }
                summary.addView(TextView(requireContext()).apply {
                    text = "ADMIN REVIEW"; textSize = 11f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(24, 139, 99))
                })
                summary.addView(TextView(requireContext()).apply {
                    text = title; textSize = 19f; setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.rgb(27, 39, 56)); setPadding(0, dp(5), 0, dp(4))
                })
                summary.addView(TextView(requireContext()).apply {
                    text = "নিচের তথ্য যাচাই করে পণ্যের সঠিক ক্যাটাগরি নির্ধারণ করুন।"
                    textSize = 13f; setTextColor(Color.rgb(108, 120, 137))
                })
                body.addView(summary, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

                val imageCard = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = cardBg()
                }
                val image = ImageView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(-1, dp(210))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = "পণ্যের ছবি"
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(241, 244, 248)); cornerRadius = dp(12).toFloat()
                    }
                    clipToOutline = true
                }
                val fallback = TextView(requireContext()).apply {
                    text = if (imageUrl.isNullOrBlank()) "এই পণ্যের ছবি সংরক্ষিত নেই" else "ছবি লোড করা যায়নি"
                    gravity = Gravity.CENTER; textSize = 13f
                    setTextColor(Color.rgb(112, 122, 138)); visibility = View.GONE
                    layoutParams = LinearLayout.LayoutParams(-1, dp(210))
                }
                if (imageUrl.isNullOrBlank()) {
                    image.visibility = View.GONE; fallback.visibility = View.VISIBLE
                } else {
                    image.load(imageUrl) {
                        crossfade(true)
                        listener(onError = { _, _ -> image.visibility = View.GONE; fallback.visibility = View.VISIBLE })
                    }
                    image.setOnClickListener { ImageViewer(requireContext()).show(imageUrl) }
                }
                imageCard.addView(image); imageCard.addView(fallback)
                imageCard.addView(TextView(requireContext()).apply {
                    text = "ছবিটি বড় করে দেখতে ছবির ওপর চাপ দিন"
                    textSize = 11f; gravity = Gravity.CENTER
                    setTextColor(Color.rgb(125, 135, 149)); setPadding(0, dp(8), 0, 0)
                })
                body.addView(imageCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

                val details = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14))
                    background = cardBg()
                }
                details.addView(TextView(requireContext()).apply {
                    text = "ক্যাটাগরি বিশ্লেষণ"; textSize = 15f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(30, 42, 59))
                    setPadding(0, 0, 0, dp(8))
                })
                fun detail(label: String, value: String, color: Int = Color.rgb(60, 72, 89)) {
                    details.addView(TextView(requireContext()).apply {
                        text = label; textSize = 11f; setTextColor(Color.rgb(125, 135, 149))
                        setPadding(0, dp(6), 0, 0)
                    })
                    details.addView(TextView(requireContext()).apply {
                        text = value; textSize = 14f; setTypeface(typeface, Typeface.BOLD)
                        setTextColor(color); setPadding(0, dp(2), 0, 0)
                    })
                }
                detail("বর্তমান ক্যাটাগরি", previous)
                detail("সাপ্লায়ার ক্যাটাগরি", review.raw_category?.takeIf { it.isNotBlank() } ?: "তথ্য নেই")
                detail("AI-এর প্রস্তাব", suggested?.name ?: "নিশ্চিত প্রস্তাব নেই", Color.rgb(25, 105, 177))
                detail("AI confidence", "${confidence}%")
                val confidenceTrack = android.widget.FrameLayout(requireContext()).apply {
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(232, 237, 243)); cornerRadius = dp(6).toFloat()
                    }; clipToOutline = true
                }
                confidenceTrack.addView(View(requireContext()).apply {
                    setBackgroundColor(if (confidence >= 80) Color.rgb(25, 155, 105)
                    else if (confidence >= 50) Color.rgb(224, 153, 45) else Color.rgb(205, 76, 76))
                }, android.widget.FrameLayout.LayoutParams(
                    ((resources.displayMetrics.widthPixels - dp(72)) * confidence / 100).coerceAtLeast(dp(2)), dp(7)
                ))
                details.addView(confidenceTrack, LinearLayout.LayoutParams(-1, dp(7)).apply {
                    topMargin = dp(8); bottomMargin = dp(4)
                })
                detail("ম্যাচের ধরন", review.match_type ?: "তথ্য নেই")
                body.addView(details, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

                val picker = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(16))
                    background = cardBg()
                }
                picker.addView(TextView(requireContext()).apply {
                    text = "সঠিক ক্যাটাগরি নির্বাচন করুন"; textSize = 16f
                    setTypeface(typeface, Typeface.BOLD); setTextColor(Color.rgb(27, 39, 56))
                })
                picker.addView(TextView(requireContext()).apply {
                    text = "AI-এর প্রস্তাবটি যাচাই করে প্রয়োজন হলে অন্য ক্যাটাগরি বেছে নিন।"
                    textSize = 12f; setTextColor(Color.rgb(111, 122, 138))
                    setPadding(0, dp(4), 0, dp(12))
                })
                val spinner = Spinner(requireContext()).apply {
                    adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categories.map { it.name })
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE); cornerRadius = dp(11).toFloat()
                        setStroke(dp(1), Color.rgb(205, 214, 225))
                    }
                    setPadding(dp(10), 0, dp(10), 0)
                    val suggestedIndex = categories.indexOfFirst { it.id == review.suggested_category_id }
                    setSelection(if (suggestedIndex >= 0) suggestedIndex else 0)
                }
                picker.addView(spinner, LinearLayout.LayoutParams(-1, dp(54)))
                body.addView(picker)
                scroll.addView(body)
                page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

                val footer = LinearLayout(requireContext()).apply {
                    setPadding(dp(14), dp(10), dp(14), dp(14)); setBackgroundColor(Color.WHITE)
                }
                val later = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "পরে"; isAllCaps = false; setOnClickListener { dialog.dismiss() }
                }
                val skip = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "স্কিপ"; isAllCaps = false
                }
                val save = MaterialButton(requireContext()).apply {
                    text = "সঠিক ক্যাটাগরি সেভ"; isAllCaps = false
                }
                footer.addView(later, LinearLayout.LayoutParams(0, dp(50), 0.8f).apply { marginEnd = dp(6) })
                footer.addView(skip, LinearLayout.LayoutParams(0, dp(50), 0.8f).apply { marginEnd = dp(6) })
                footer.addView(save, LinearLayout.LayoutParams(0, dp(50), 1.5f))
                page.addView(footer)
                skip.setOnClickListener { dialog.dismiss(); showReview(index + 1) }
                save.setOnClickListener {
                    val selected = categories.getOrNull(spinner.selectedItemPosition) ?: return@setOnClickListener
                    save.isEnabled = false; skip.isEnabled = false; later.isEnabled = false
                    save.text = "সেভ হচ্ছে..."
                    viewLifecycleOwner.lifecycleScope.launch {
                        runCatching {
                            catalogViewModel.approveCategoryReview(review.product_id, selected.id)
                            catalogViewModel.refreshCatalogTable("products").join()
                            pendingCategoryReviewCount = (reviews.size - index - 1).coerceAtLeast(0)
                            dialog.dismiss()
                            showReview(index + 1)
                        }.onFailure {
                            save.isEnabled = true; skip.isEnabled = true; later.isEnabled = true
                            save.text = "সঠিক ক্যাটাগরি সেভ"
                            catalogViewModel.showMsg("ক্যাটাগরি সেভ হয়নি: ${it.message}", true)
                        }
                    }
                }
                dialog.setContentView(page)
                dialog.show()
                dialog.window?.apply {
                    setBackgroundDrawableResource(android.R.color.transparent)
                    setLayout(-1, -1)
                    setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                }
            }
            showReview(0)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class ProductAdapter(
    private val onStockChange: (Product, Int) -> Unit,
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit,
    private val onImageClick: (Product) -> Unit,
    private val sourceForProduct: (Product) -> CatalogProductSource,
    private val sourceLabelForProduct: (Product) -> String,
    private val onDetails: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.VH>(Diff) {

    inner class VH(
        val b: ItemProductBinding
    ) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ) = VH(
        ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
    )

    override fun onBindViewHolder(
        holder: VH,
        position: Int
    ) {

        val item = getItem(position)

        with(holder.b) {

            ivProduct.load(item.image_url.takeIf { it.isNotBlank() }) {
                // Product cards are thumbnails, not full-screen photos. Avoid decoding
                // unnecessarily large source images while scrolling a dense grid.
                crossfade(false)
                size(320, 320)
                placeholder(CoreR.drawable.ic_logo_placeholder)
                error(CoreR.drawable.ic_logo_placeholder)
            }
            ivProduct.contentDescription = "${item.title} পণ্যের ছবি, বড় করে দেখতে চাপ দিন"

            tvProdTitle.text = item.title
            val source = sourceForProduct(item)
            tvProductSource.text = sourceLabelForProduct(item)
            tvProductSource.setTextColor(
                when (source) {
                    CatalogProductSource.OWN -> Color.rgb(23, 107, 80)
                    CatalogProductSource.SUPPLIER -> Color.rgb(150, 92, 20)
                    CatalogProductSource.SYNCED -> Color.rgb(45, 91, 150)
                }
            )
            tvProdPriceStock.text = "৳${item.price.toInt()}"
            tvProdPriceStock.setTextColor(Color.rgb(11, 59, 130))
            tvStockLabel.text = "▣ Stock: ${item.stock}"
            val status = when {
                item.stock <= 0 -> Triple("⊗ Out of Stock", Color.rgb(252, 234, 236), Color.rgb(180, 35, 58))
                item.stock <= 10 -> Triple("⚠ Low Stock", Color.rgb(255, 243, 223), Color.rgb(181, 111, 13))
                else -> Triple("✓ In Stock", Color.rgb(221, 244, 233), Color.rgb(19, 122, 85))
            }
            tvProductStatus.text = status.first
            tvProductStatus.setBackgroundColor(status.second)
            tvProductStatus.setTextColor(status.third)
            // Cache the nullable cross-module property to make Kotlin smart-casting safe.
            val oldPrice = item.old_price
            if (oldPrice != null && oldPrice > item.price && oldPrice > 0) {
                tvProdOldPrice.visibility = View.VISIBLE
                tvProdOldPrice.text = "৳${oldPrice.toInt()}"
                tvProdOldPrice.paintFlags = tvProdOldPrice.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                val discount = (((oldPrice - item.price) / oldPrice) * 100).toInt()
                tvProdDiscount.visibility = View.VISIBLE
                tvProdDiscount.text = "-${discount}%"
            } else {
                tvProdOldPrice.visibility = View.GONE
                tvProdDiscount.visibility = View.GONE
            }

            ivProduct.setOnClickListener { onDetails(item) }
            tvProdTitle.setOnClickListener { onDetails(item) }
            tvProdPriceStock.setOnClickListener { onDetails(item) }

            btnEditProd.setOnClickListener {
                onEdit(item)
            }

            btnDelProd.setOnClickListener {
                onDelete(item)
            }
        }
    }

    companion object Diff : DiffUtil.ItemCallback<Product>() {

        override fun areItemsTheSame(
            oldItem: Product,
            newItem: Product
        ) = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: Product,
            newItem: Product
        ) = oldItem == newItem
    }
}
