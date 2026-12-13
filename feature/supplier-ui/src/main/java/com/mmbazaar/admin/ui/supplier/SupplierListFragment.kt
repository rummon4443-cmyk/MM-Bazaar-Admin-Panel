package com.mmbazaar.admin.ui.supplier

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SupplierListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    internal val viewModel: SupplierViewModel by activityViewModels()
    internal val supplierViewModel: SupplierViewModel get() = viewModel
    private var searchQuery = ""
    private var refreshJob: Job? = null
    private var refreshInProgress = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)

        val adapter = SupplierRowAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isBlank()) {
                "এখনো কোনো সাপ্লায়ার যোগ করা হয়নি"
            } else {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো সাপ্লায়ার পাওয়া যায়নি"
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "🚚 সাপ্লায়ার তালিকা"
        binding.tvSecDescription.text = "সাপ্লায়ার, পেমেন্ট, পণ্য এবং সিঙ্ক রিপোর্ট পরিচালনা করুন"
        binding.fabAdd.text = "＋ নতুন সাপ্লায়ার"
        binding.fabAdd.visibility = View.VISIBLE
        binding.fabAdd.setOnClickListener { showSupplierDialog(null) }
        binding.swipeRefreshList.setOnRefreshListener { refreshSuppliers() }
        binding.btnSecRefresh.setOnClickListener { refreshSuppliers() }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            renderCurrent(adapter)
        }

        renderCurrent(adapter)
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.toastEvent.collectLatest { (message, _) ->
                android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        refreshSuppliers()
    }

    private fun refreshSuppliers() {
        if (refreshInProgress) return
        refreshInProgress = true
        _binding?.swipeRefreshList?.isRefreshing = true
        _binding?.btnSecRefresh?.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshSupplierList().join()
            viewModel.showMsg("সাপ্লায়ার তালিকা আপডেট হয়েছে")
            refreshInProgress = false
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun renderCurrent(adapter: SupplierRowAdapter) {
        refreshJob?.cancel()
        refreshJob = viewLifecycleOwner.lifecycleScope.launch {
            combine(viewModel.suppliers, viewModel.products) { suppliers, products ->
                suppliers to products
            }.collectLatest { (suppliers, products) ->
                val rows = suppliers.map { supplier ->
                    val productCount = products.count { it.supplier_id == supplier.id }
                    val isResellhat = supplier.id == "fw2EDBdANABh1eilCTXd" ||
                        supplier.name.contains("resell", ignoreCase = true)
                    val actions = mutableListOf<Pair<String, () -> Unit>>()
                    if (supplier.whatsapp.isNotBlank()) {
                        actions.add("🟢 WA" to {
                            AdminUtils.openWhatsApp(
                                requireContext(),
                                supplier.whatsapp,
                                "হ্যালো ${supplier.name}"
                            )
                        })
                    }
                    actions.add("📒 COD হিসাব" to { showSupplierLedgerDialog(supplier) })
                    actions.add("↕ সমন্বয়" to { showSupplierAdjustmentDialog(supplier) })
                    actions.add("এডিট" to { showSupplierDialog(supplier) })
                    if (isResellhat) {
                        actions.add("রিসেট" to { showResellhatResetConfirmation(supplier) })
                        actions.add(0, "📊 Sync রিপোর্ট" to { openResellhatDashboard(supplier.id) })
                    } else {
                        actions.add("ডিলিট" to {
                            confirmDestructive(
                                "সাপ্লায়ার ডিলিট",
                                "${supplier.name} সাপ্লায়ারটি মুছে ফেলবেন? সংশ্লিষ্ট পণ্যের সংযোগ বিচ্ছিন্ন হবে।"
                            ) {
                                viewModel.runTask("ডিলিট হয়েছে", "suppliers", "products") {
                                    supplierViewModel.deleteSupplier(supplier.id)
                                }
                            }
                        })
                    }
                    SupplierRow(
                        title = supplier.name,
                        subtitle = "📞 ${supplier.phone} • $productCount পণ্য • COD হিসাব দেখুন",
                        badge = if (isResellhat) "LIVE REPORT" else null,
                        actions = actions,
                        onRowClick = if (isResellhat) ({ openResellhatDashboard(supplier.id) }) else null
                    )
                }
                val filtered = if (searchQuery.isBlank()) rows else rows.filter {
                    it.title.contains(searchQuery, true) ||
                        it.subtitle.contains(searchQuery, true) ||
                        it.badge?.contains(searchQuery, true) == true
                }
                adapter.submit(filtered)
            }
        }
    }

    override fun onDestroyView() {
        refreshJob?.cancel()
        super.onDestroyView()
        _binding = null
    }
}

private data class SupplierRow(
    val title: String,
    val subtitle: String,
    val badge: String? = null,
    val actions: List<Pair<String, () -> Unit>> = emptyList(),
    val onRowClick: (() -> Unit)? = null
)

private class SupplierRowAdapter(
    private val onCountChanged: (Int) -> Unit
) : RecyclerView.Adapter<SupplierRowAdapter.ViewHolder>() {
    private var items = emptyList<SupplierRow>()

    fun submit(rows: List<SupplierRow>) {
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
        val row = items[position]
        with(holder.binding) {
            tvRowTitle.text = row.title
            tvRowSubtitle.text = row.subtitle
            ivThumb.visibility = View.GONE
            tvRowBadge.visibility = if (row.badge == null) View.GONE else View.VISIBLE
            tvRowBadge.text = row.badge
            llRowActions.removeAllViews()
            row.actions.forEach { (label, action) ->
                val button = MaterialButton(
                    root.context,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = label
                    textSize = 11f
                    isAllCaps = false
                    cornerRadius = (12 * root.resources.displayMetrics.density).toInt()
                    minWidth = 0
                    minHeight = (38 * root.resources.displayMetrics.density).toInt()
                    setPadding(
                        (12 * root.resources.displayMetrics.density).toInt(), 0,
                        (12 * root.resources.displayMetrics.density).toInt(), 0
                    )
                    setOnClickListener { action() }
                }
                llRowActions.addView(button, LinearLayout.LayoutParams(-2, -2).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
            root.isClickable = row.onRowClick != null
            root.setOnClickListener { row.onRowClick?.invoke() }
        }
    }
}
