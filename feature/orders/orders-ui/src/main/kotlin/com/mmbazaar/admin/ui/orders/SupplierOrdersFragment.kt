package com.mmbazaar.admin.ui.orders

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mmbazaar.admin.core.model.Order
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Dedicated supplier fulfillment queue. It owns supplier tracking only. */
class SupplierOrdersFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "সাপ্লায়ার ফুলফিলমেন্ট"
        binding.tvSecDescription.text = "সাপ্লায়ার অর্ডার ID, অবস্থা ও ট্র্যাকিং আলাদাভাবে পরিচালনা করুন"
        binding.fabAdd.visibility = View.GONE
        binding.etSecSearch.visibility = View.GONE
        (binding.etSecSearch.parent as? View)?.visibility = View.GONE
        val adapter = SupplierQueueAdapter(::editSupplierFulfillment) { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = "এখন কোনো সাপ্লায়ার পণ্যের অর্ডার নেই"
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.adapter = adapter
        binding.swipeRefreshList.setOnRefreshListener { refresh() }
        binding.btnSecRefresh.setOnClickListener { refresh() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.orders.collect { adapter.submit(it, viewModel.products.value) }
                }
                launch {
                    viewModel.products.collect { adapter.submit(viewModel.orders.value, it) }
                }
            }
        }
        viewModel.refreshSupplierContext()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun refresh() {
        binding.swipeRefreshList.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshSupplierContext().join()
            _binding?.swipeRefreshList?.isRefreshing = false
        }
    }

    private fun editSupplierFulfillment(order: Order) {
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = runCatching { viewModel.fetchSupplierFulfillment(order.id) }.getOrNull()
            if (!isAdded) return@launch
            val box = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 8, 24, 4)
            }
            fun field(label: String, value: String, multiline: Boolean = false): TextInputEditText {
                val wrap = TextInputLayout(requireContext()).apply {
                    hint = label
                    boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 }
                }
                val edit = TextInputEditText(requireContext()).apply {
                    setText(value)
                    if (multiline) { minLines = 2; maxLines = 4 } else setSingleLine(true)
                }
                wrap.addView(edit)
                box.addView(wrap)
                return edit
            }
            val orderId = field("সাপ্লায়ার অর্ডার ID", saved?.get("supplier_order_id")?.jsonPrimitive?.contentOrNull.orEmpty())
            val statuses = listOf("not_ordered", "ordered", "processing", "shipped", "delivered", "cancelled", "returned")
            val labels = listOf("অর্ডার হয়নি", "অর্ডার হয়েছে", "প্রসেসিং", "শিপড", "ডেলিভার্ড", "বাতিল", "রিটার্ন")
            val spinner = android.widget.Spinner(requireContext()).apply {
                adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)
                val current = saved?.get("supplier_order_status")?.jsonPrimitive?.contentOrNull ?: "not_ordered"
                setSelection(statuses.indexOf(current).coerceAtLeast(0))
            }
            box.addView(spinner)
            val courier = field("সাপ্লায়ার কুরিয়ার", saved?.get("supplier_courier")?.jsonPrimitive?.contentOrNull.orEmpty())
            val tracking = field("সাপ্লায়ার ট্র্যাকিং ID", saved?.get("supplier_tracking_id")?.jsonPrimitive?.contentOrNull.orEmpty())
            val note = field("অভ্যন্তরীণ নোট", saved?.get("supplier_order_note")?.jsonPrimitive?.contentOrNull.orEmpty(), true)
            val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("সাপ্লায়ার অর্ডার · #${order.id.take(8)}")
                .setView(android.widget.ScrollView(requireContext()).apply { addView(box) })
                .setNegativeButton("বন্ধ", null)
                .setPositiveButton("তথ্য সেভ", null)
                .create()
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val id = orderId.text?.toString()?.trim().orEmpty()
                    val status = statuses[spinner.selectedItemPosition]
                    if (status != "not_ordered" && id.isBlank()) {
                        orderId.error = "সাপ্লায়ার অর্ডার ID লিখুন"
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    viewModel.runTask("সাপ্লায়ার fulfillment তথ্য সেভ হয়েছে", "orders") {
                        viewModel.saveSupplierFulfillment(
                            order.id, id, status,
                            courier.text?.toString()?.trim().orEmpty(),
                            tracking.text?.toString()?.trim().orEmpty(),
                            note.text?.toString()?.trim().orEmpty()
                        )
                    }
                }
            }
            dialog.show()
        }
    }

    private fun statusLabel(status: String) = when (status.lowercase()) {
        "pending" -> "পেন্ডিং"; "confirmed" -> "কনফার্মড"; "processing" -> "প্রসেসিং"; "supplier_ordered" -> "সাপ্লায়ার অর্ডার"; "shipped" -> "শিপড"; "delivered" -> "ডেলিভার্ড"; "cancelled" -> "বাতিল"; else -> status
    }

    private class SupplierQueueAdapter(
        private val onEdit: (Order) -> Unit,
        private val onCount: (Int) -> Unit
    ) : RecyclerView.Adapter<SupplierQueueAdapter.Holder>() {
        private var rows = emptyList<Order>()
        private var products = emptyMap<String, Product>()
        fun submit(orders: List<Order>, productRows: List<Product>) {
            products = productRows.associateBy { it.id }
            rows = orders.filter { order ->
                order.items.any { item ->
                    val supplierId = item.supplierId ?: products[item.id]?.supplier_id
                    !supplierId.isNullOrBlank() && supplierId != "own"
                }
            }
            notifyDataSetChanged()
            onCount(rows.size)
        }
        inner class Holder(val row: ItemSimpleRowBinding) : RecyclerView.ViewHolder(row.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
            ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
        override fun getItemCount() = rows.size
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val order = rows[position]
            with(holder.row) {
                tvRowTitle.text = "অর্ডার #${order.id.take(8).uppercase()}  ·  ৳${order.total_amount.toInt()}"
                tvRowSubtitle.text = "গ্রাহক: ${order.customer_name}  ·  ${order.phone}\n${order.items.sumOf { it.qty }} পিস পণ্য  ·  ${statusLabel(order.status)}"
                ivThumb.visibility = View.GONE
                tvRowBadge.visibility = View.VISIBLE
                tvRowBadge.text = "সাপ্লায়ার"
                llRowActions.removeAllViews()
                val button = MaterialButton(root.context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "সাপ্লায়ার অর্ডার পরিচালনা"
                    isAllCaps = false
                    cornerRadius = (14 * root.resources.displayMetrics.density).toInt()
                    minHeight = (46 * root.resources.displayMetrics.density).toInt()
                    backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(29, 55, 82))
                    setTextColor(android.graphics.Color.WHITE)
                    setOnClickListener { onEdit(order) }
                }
                llRowActions.addView(button)
            }
        }
    }
}
