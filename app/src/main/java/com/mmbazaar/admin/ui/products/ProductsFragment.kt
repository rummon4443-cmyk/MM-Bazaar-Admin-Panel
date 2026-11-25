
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
import kotlinx.coroutines.launch

class ProductsFragment : Fragment(R.layout.fragment_products) {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminViewModel by activityViewModels()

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
