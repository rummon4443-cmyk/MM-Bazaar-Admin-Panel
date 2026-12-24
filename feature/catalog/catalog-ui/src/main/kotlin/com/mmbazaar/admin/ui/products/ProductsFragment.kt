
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
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class ProductsFragment : Fragment(CatalogR.layout.fragment_products) {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private val catalogViewModel: CatalogViewModel by activityViewModels()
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



,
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
