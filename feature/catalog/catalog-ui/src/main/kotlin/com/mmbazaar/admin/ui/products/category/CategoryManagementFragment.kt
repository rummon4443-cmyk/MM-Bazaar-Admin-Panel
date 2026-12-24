package com.mmbazaar.admin.ui.products

import com.mmbazaar.admin.ui.AdminToast
import android.app.AlertDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.ScrollView
import android.widget.TextView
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
                    viewModel.toastEvent.collect { (message, isError) ->
                        AdminToast.show(binding.root, message, isError)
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
        val dialog = Dialog(requireContext())
        val page = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 248, 250))
        }

        val header = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            setBackgroundColor(Color.WHITE)
        }
        val close = TextView(requireContext()).apply {
            text = "‹"
            textSize = 34f
            setTextColor(Color.rgb(32, 39, 49))
            gravity = Gravity.CENTER
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(close, LinearLayout.LayoutParams(dp(42), dp(44)))
        val heading = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        heading.addView(TextView(requireContext()).apply {
            text = if (category == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি এডিট"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(25, 32, 42))
        })
        heading.addView(TextView(requireContext()).apply {
            text = "ক্যাটাগরির তথ্য ও প্রদর্শনের ক্রম নির্ধারণ করুন"
            textSize = 12f
            setTextColor(Color.rgb(112, 120, 132))
        })
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(header, LinearLayout.LayoutParams(-1, -2))

        val scroll = ScrollView(requireContext())
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(24))
        }
        val intro = TextView(requireContext()).apply {
            text = "ক্যাটাগরি সেটআপ"
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(35, 44, 57))
        }
        form.addView(intro)
        form.addView(TextView(requireContext()).apply {
            text = "সঠিক নাম ব্যবহার করুন, যাতে পণ্যগুলো সহজে খুঁজে পাওয়া যায়।"
            textSize = 13f
            setTextColor(Color.rgb(112, 120, 132))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5); bottomMargin = dp(22) })

        fun fieldLabel(label: String) {
            form.addView(TextView(requireContext()).apply {
                text = label
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(54, 63, 76))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14); bottomMargin = dp(7) })
        }
        fun fieldBackground() = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.rgb(222, 226, 232))
        }

        fieldLabel("ক্যাটাগরির নাম *")
        val name = EditText(requireContext()).apply {
            hint = "যেমন: ইলেকট্রনিক্স"
            setText(category?.name.orEmpty())
            setSingleLine(true)
            textSize = 15f
            setPadding(dp(14), 0, dp(14), 0)
            background = fieldBackground()
            setTextColor(Color.rgb(35, 44, 57))
        }
        form.addView(name, LinearLayout.LayoutParams(-1, dp(54)))

        fieldLabel("সাজানোর ক্রম")
        val order = EditText(requireContext()).apply {
            hint = "১"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((category?.sort_order ?: 1).toString())
            setSingleLine(true)
            textSize = 15f
            setPadding(dp(14), 0, dp(14), 0)
            background = fieldBackground()
            setTextColor(Color.rgb(35, 44, 57))
        }
        form.addView(order, LinearLayout.LayoutParams(-1, dp(54)))
        form.addView(TextView(requireContext()).apply {
            text = "কম নম্বরের ক্যাটাগরি তালিকায় আগে দেখানো হবে।"
            textSize = 12f
            setTextColor(Color.rgb(112, 120, 132))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })

        val active = CheckBox(requireContext()).apply {
            text = "ক্যাটাগরি সক্রিয় রাখুন"
            textSize = 14f
            setTextColor(Color.rgb(54, 63, 76))
            isChecked = category?.is_active ?: true
            buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(22, 163, 104))
        }
        val statusCard = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = fieldBackground()
            addView(active)
            addView(TextView(requireContext()).apply {
                text = "নিষ্ক্রিয় করলে এই ক্যাটাগরি নতুন পণ্য বাছাইয়ের তালিকায় দেখানো হবে না।"
                textSize = 12f
                setTextColor(Color.rgb(112, 120, 132))
                setPadding(dp(34), 0, 0, 0)
            })
        }
        form.addView(statusCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        scroll.addView(form)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        val cancel = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "বাতিল"
            isAllCaps = false
            setOnClickListener { dialog.dismiss() }
        }
        val save = MaterialButton(requireContext()).apply {
            text = if (category == null) "ক্যাটাগরি তৈরি করুন" else "পরিবর্তন সেভ করুন"
            isAllCaps = false
            setOnClickListener {
                val categoryName = name.text.toString().trim()
                val sortOrder = order.text.toString().toIntOrNull()
                when {
                    categoryName.isBlank() -> {
                        name.error = "ক্যাটাগরির নাম লিখুন"
                        name.requestFocus()
                    }
                    sortOrder == null || sortOrder < 0 -> {
                        order.error = "শূন্য বা তার বেশি সংখ্যা দিন"
                        order.requestFocus()
                    }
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
        footer.addView(cancel, LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(10) })
        footer.addView(save, LinearLayout.LayoutParams(0, dp(50), 1.5f))
        page.addView(footer, LinearLayout.LayoutParams(-1, -2))

        dialog.setContentView(page)
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(-1, -1)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            setWindowAnimations(android.R.style.Animation_Activity)
        }
        dialog.show()
        dialog.window?.setLayout(-1, -1)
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
