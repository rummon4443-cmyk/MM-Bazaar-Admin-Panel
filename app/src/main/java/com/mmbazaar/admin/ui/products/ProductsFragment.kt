
package com.mmbazaar.admin.ui.products

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.databinding.FragmentProductsBinding
import com.mmbazaar.admin.databinding.ItemProductBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.ProductFilter
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class ProductsFragment : Fragment(R.layout.fragment_products) {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminViewModel by activityViewModels()
    private var categoryAuditJob: Job? = null

    companion object {
        fun newInstance(onlyOwn: Boolean) = ProductsFragment().apply {
            arguments = Bundle().apply {
                putBoolean("OWN", onlyOwn)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        _binding = FragmentProductsBinding.bind(view)

        val onlyOwn = arguments?.getBoolean("OWN") ?: false

        if (onlyOwn) {
            binding.tvProdHeader.text = "🏠 নিজস্ব পণ্য"
            viewModel.productFilter.value = ProductFilter.OWN
            binding.chipOwn.isChecked = true
        } else {
            viewModel.productFilter.value = ProductFilter.ALL
            binding.chipAll.isChecked = true
        }

        val adapter = ProductAdapter(
            onStockChange = { product, delta ->
                viewModel.runTask("স্টক আপডেট হয়েছে", "products") {
                    viewModel.repo.adjustSimpleStock(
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
                AlertDialog.Builder(requireContext())
                    .setTitle("প্রোডাক্ট ডিলিট?")
                    .setMessage(
                        "'${product.title}' এবং এর সব রিভিউ ডিলিট হবে।"
                    )
                    .setPositiveButton("ডিলিট") { _, _ ->
                        viewModel.runTask(
                            "প্রোডাক্ট ডিলিট হয়েছে",
                            "products"
                        ) {
                            viewModel.repo.deleteProduct(product.id)
                        }
                    }
                    .setNegativeButton("বাতিল", null)
                    .show()
            },

            onImageClick = { product ->
                ProductImageViewer(requireContext()).show(
                    product.image_url.ifBlank {
                        "https://via.placeholder.com/150"
                    }
                )
            }
        )

        binding.rvProducts.layoutManager =
            GridLayoutManager(requireContext(), 2)

        binding.rvProducts.adapter = adapter

        binding.swipeRefreshProd.setOnRefreshListener {
            lifecycleScope.launch {
                runCatching {
                    viewModel.refreshTable("products")
                }

                _binding?.swipeRefreshProd?.isRefreshing = false
            }
        }

        binding.btnAddProduct.setOnClickListener {
            ProductFormBottomSheet
                .newInstance(null, onlyOwn)
                .show(parentFragmentManager, "prodForm")
        }

        binding.btnCategoryReview.setOnClickListener {
            showCategoryReviewQueue()
        }

        binding.btnCategoryAiAudit.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("সব পণ্যের ছবি দিয়ে AI ক্যাটাগরি যাচাই")
                .setMessage("এটি সব ২,১৭২টি পণ্যকে ৫টি করে ব্যাচে যাচাই করবে। প্রতিটি পণ্যের জন্য আলাদা image-only ও text-only AI পরীক্ষা হবে। নিশ্চিত মিল না পেলে পণ্যটি ভুল ক্যাটাগরিতে না রেখে Admin review-তে পাঠানো হবে। স্ক্রিন খোলা রাখুন। Gemini API quota/billing প্রযোজ্য হতে পারে। প্রথমে Supabase Edge Function secret হিসেবে GEMINI_API_KEY যোগ করুন।")
                .setPositiveButton("সম্পূর্ণ অডিট শুরু") { _, _ -> runFullCategoryAiAudit() }
                .setNegativeButton("বাতিল", null)
                .show()
        }

        binding.btnExportCatalog.setOnClickListener {
            AdminUtils.shareCatalogImages(
                requireContext(),
                viewModel.filteredProducts.value
            )
        }

        binding.etProdSearch.setText(
            viewModel.productSearchQuery.value
        )

        binding.etProdSearch.doAfterTextChanged {
            viewModel.productSearchQuery.value =
                it?.toString().orEmpty()
        }

        binding.chipGroupProdFilter.setOnCheckedStateChangeListener {
                _, ids ->

            viewModel.productFilter.value = when (ids.firstOrNull()) {
                R.id.chipOut -> ProductFilter.OUT_OF_STOCK
                R.id.chipOwn -> ProductFilter.OWN
                R.id.chipSup -> ProductFilter.SUPPLIER
                else -> ProductFilter.ALL
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                viewModel.filteredProducts.collect {
                    adapter.submitList(it)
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
                    val result = viewModel.repo.runCategoryVisionBatch(5)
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
                viewModel.refreshTable("products")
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

    private fun showCategoryReviewQueue() {
        viewLifecycleOwner.lifecycleScope.launch {
            val reviews = runCatching { viewModel.repo.fetchCategoryReviews() }
                .getOrElse {
                    viewModel.showMsg("ক্যাটাগরি রিভিউ লোড হয়নি: ${it.message}", true)
                    return@launch
                }
            val categories = viewModel.categories.value.filter { it.is_active }
            if (reviews.isEmpty()) {
                AlertDialog.Builder(requireContext())
                    .setTitle("ক্যাটাগরি রিভিউ")
                    .setMessage("এখন কোনো অনিশ্চিত ক্যাটাগরির পণ্য নেই।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
                return@launch
            }
            if (categories.isEmpty()) {
                viewModel.showMsg("আগে সক্রিয় ক্যাটাগরি তৈরি করুন", true)
                return@launch
            }

            val productsById = viewModel.products.value.associateBy { it.id }
            fun showReview(index: Int) {
                if (!isAdded) return
                if (index >= reviews.size) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("রিভিউ সম্পন্ন")
                        .setMessage("${reviews.size}টি পণ্যের রিভিউ শেষ হয়েছে।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                    return
                }
                val review = reviews[index]
                val product = productsById[review.product_id]
                val title = product?.title?.ifBlank { "নাম পাওয়া যায়নি" } ?: "পণ্য পাওয়া যায়নি"
                val confidence = ((review.confidence ?: 0.0) * 100).toInt()
                val previousCategory = categories.firstOrNull { it.id == review.previous_category_id }?.name ?: "নির্ধারিত ছিল না"
                val message = "পণ্য: $title\nআগের ক্যাটাগরি (শুধু রেফারেন্স): $previousCategory\nSupplier Category: ${review.raw_category.orEmpty()}\nAI প্রস্তাব: ${categories.firstOrNull { it.id == review.suggested_category_id }?.name ?: "নিশ্চিত নয়"}\nConfidence: $confidence%\n\nসঠিক ক্যাটাগরি নির্বাচন করুন।"
                AlertDialog.Builder(requireContext())
                    .setTitle("ক্যাটাগরি রিভিউ ${index + 1}/${reviews.size}")
                    .setMessage(message)
                    .setItems(categories.map { it.name }.toTypedArray()) { _, which ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            runCatching {
                                viewModel.repo.approveCategoryReview(review.product_id, categories[which].id)
                                viewModel.refreshTable("products")
                                showReview(index + 1)
                            }.onFailure {
                                viewModel.showMsg("ক্যাটাগরি সেভ হয়নি: ${it.message}", true)
                            }
                        }
                    }
                    .setNeutralButton("স্কিপ") { _, _ -> showReview(index + 1) }
                    .setNegativeButton("পরে", null)
                    .show()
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
    private val onImageClick: (Product) -> Unit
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

            ivProduct.load(
                item.image_url.ifBlank {
                    "https://via.placeholder.com/150"
                }
            ) {
                crossfade(true)
            }

            tvProdTitle.text = item.title

            tvProdPriceStock.text =
                "৳${item.price.toInt()} | স্টক: ${item.stock}"

            // ছবিতে ক্লিক করলে ফুলস্ক্রিন ভিউয়ার খুলবে
            ivProduct.setOnClickListener {
                onImageClick(item)
            }

            btnStockMinus.setOnClickListener {
                onStockChange(item, -1)
            }

            btnStockPlus.setOnClickListener {
                onStockChange(item, +1)
            }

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
