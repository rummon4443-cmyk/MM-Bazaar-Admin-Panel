package com.mmbazaar.admin.ui.products

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.data.model.Category
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.launch

/** Catalog-owned category management screen. */
class CategoryManagementFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CatalogViewModel by activityViewModels()
    private var searchQuery = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        val adapter = CategoryAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isBlank()) {
                "এখনো কোনো ক্যাটাগরি তৈরি করা হয়নি"
            } else {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো ক্যাটাগরি পাওয়া যায়নি"
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "📑 ক্যাটাগরি"
        binding.tvSecDescription.text = "ক্যাটাগরি তৈরি, সাজানো ও সক্রিয়তা নিয়ন্ত্রণ করুন"
        binding.fabAdd.text = "＋ নতুন ক্যাটাগরি"
        binding.fabAdd.visibility = View.VISIBLE
        binding.fabAdd.setOnClickListener { showCategoryDialog(null) }
        binding.swipeRefreshList.setOnRefreshListener { refreshCategories() }
        binding.btnSecRefresh.setOnClickListener { refreshCategories() }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            adapter.submit(filter(viewModel.categories.value))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.categories.collect { adapter.submit(filter(it)) }
                }
                launch {
                    viewModel.toastEvent.collect { (message, _) ->
                        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        refreshCategories()
    }

    private fun filter(categories: List<Category>) = if (searchQuery.isBlank()) categories else categories.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    private fun refreshCategories() {
        binding.swipeRefreshList.isRefreshing = true
        binding.btnSecRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshCatalogTable("categories").join()
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun showCategoryDialog(category: Category?) {
        val name = EditText(requireContext()).apply {
            hint = "ক্যাটাগরির নাম *"
            setText(category?.name.orEmpty())
            setSingleLine(true)
        }
        val order = EditText(requireContext()).apply {
            hint = "সাজানোর ক্রম"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((category?.sort_order ?: 1).toString())
            setSingleLine(true)
        }
        val active = CheckBox(requireContext()).apply {
            text = "ক্যাটাগরি সক্রিয়"
            isChecked = category?.is_active ?: true
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(4))
            addView(name, LinearLayout.LayoutParams(-1, dp(52)))
            addView(order, LinearLayout.LayoutParams(-1, dp(52)))
            addView(active)
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (category == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি এডিট")
            .setView(container)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সেভ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val categoryName = name.text.toString().trim()
                val sortOrder = order.text.toString().toIntOrNull()
                when {
                    categoryName.isBlank() -> name.error = "ক্যাটাগরির নাম লিখুন"
                    sortOrder == null || sortOrder < 0 -> order.error = "শূন্য বা তার বেশি সংখ্যা দিন"
                    else -> {
                        dialog.dismiss()
                        viewModel.runTask(
                            if (category == null) "ক্যাটাগরি তৈরি হয়েছে" else "ক্যাটাগরি আপডেট হয়েছে",
                            "categories"
                        ) {
                            viewModel.saveCategory(category?.id, categoryName, sortOrder, active.isChecked)
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(category: Category) {
        AlertDialog.Builder(requireContext())
            .setTitle("ক্যাটাগরি ডিলিট")
            .setMessage("${category.name} ক্যাটাগরিটি মুছে ফেলবেন?")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("ডিলিট") { _, _ ->
                viewModel.runTask("ক্যাটাগরি ডিলিট হয়েছে", "categories") {
                    viewModel.deleteCategory(category.id)
                }
            }.show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private inner class CategoryAdapter(
        private val onCountChanged: (Int) -> Unit
    ) : RecyclerView.Adapter<CategoryAdapter.ViewHolder>() {
        private var items = emptyList<Category>()

        fun submit(rows: List<Category>) {
            items = rows
            notifyDataSetChanged()
            onCountChanged(rows.size)
        }

        inner class ViewHolder(val binding: ItemSimpleRowBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
            ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val category = items[position]
            with(holder.binding) {
                tvRowTitle.text = category.name
                tvRowSubtitle.text = "অর্ডার: ${category.sort_order} • ${if (category.is_active) "সক্রিয়" else "নিষ্ক্রিয়"}"
                ivThumb.visibility = View.GONE
                tvRowBadge.visibility = View.GONE
                llRowActions.removeAllViews()
                listOf(
                    "এডিট" to { showCategoryDialog(category) },
                    "ডিলিট" to { confirmDelete(category) }
                ).forEach { (label, action) ->
                    val button = MaterialButton(
                        root.context,
                        null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle
                    ).apply {
                        text = label
                        isAllCaps = false
                        minWidth = 0
                        minHeight = dp(38)
                        insetTop = 0
                        insetBottom = 0
                        setOnClickListener { action() }
                    }
                    llRowActions.addView(button, LinearLayout.LayoutParams(-2, -2))
                }
            }
        }
    }
}
