package com.mmbazaar.admin.ui.orders

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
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
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.launch

internal fun formatOrderStatusLabel(status: String): String = when (status.lowercase()) {
    "pending" -> "পেন্ডিং"
    "confirmed" -> "কনফার্মড"
    "processing" -> "প্রসেসিং"
    "supplier_ordered" -> "সাপ্লায়ার অর্ডার"
    "shipped" -> "শিপড"
    "delivered" -> "ডেলিভার্ড"
    "cancelled" -> "বাতিল"
    else -> status
}

/** Dedicated courier booking and tracking queue. */
class CourierOrdersFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "কুরিয়ার ও ট্র্যাকিং"
        binding.tvSecDescription.text = "কুরিয়ার বুকিং এবং ট্র্যাকিং ID আলাদাভাবে পরিচালনা করুন"
        binding.fabAdd.visibility = View.GONE
        binding.etSecSearch.visibility = View.GONE
        (binding.etSecSearch.parent as? View)?.visibility = View.GONE
        val adapter = CourierQueueAdapter(::editCourier) { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = "এখন কোনো কুরিয়ার-যোগ্য অর্ডার নেই"
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.adapter = adapter
        binding.swipeRefreshList.setOnRefreshListener { refresh() }
        binding.btnSecRefresh.setOnClickListener { refresh() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.orders.collect { adapter.submit(it) }
            }
        }
        viewModel.refreshOrdersOnly()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun refresh() {
        binding.swipeRefreshList.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshOrdersOnly().join()
            _binding?.swipeRefreshList?.isRefreshing = false
        }
    }

    private fun editCourier(order: Order) {
        val services = listOf("Steadfast", "Pathao", "RedX", "Others")
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 8, 24, 4)
        }
        val spinner = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, services)
            val current = order.courier_info?.service.orEmpty()
            setSelection(services.indexOfFirst { it.equals(current, true) }.coerceAtLeast(0))
        }
        box.addView(spinner)
        val trackingWrap = TextInputLayout(requireContext()).apply {
            hint = "ট্র্যাকিং ID"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 }
        }
        val tracking = TextInputEditText(requireContext()).apply {
            hint = "যেমন: ST-982342"
            setText(order.courier_info?.trackingId.orEmpty())
            setSingleLine(true)
        }
        trackingWrap.addView(tracking)
        box.addView(trackingWrap)
        val dialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("কুরিয়ার বুকিং · #${order.id.take(8)}")
            .setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("বুকিং সেভ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val trackingId = tracking.text?.toString()?.trim().orEmpty()
                if (trackingId.isBlank()) {
                    trackingWrap.error = "ট্র্যাকিং ID লিখুন"
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewModel.runTask("কুরিয়ার ট্র্যাকিং তথ্য সেভ হয়েছে", "orders") {
                    viewModel.dispatchCourier(order, spinner.selectedItem.toString(), trackingId)
                }
            }
        }
        dialog.show()
    }

    private class CourierQueueAdapter(
        private val onEdit: (Order) -> Unit,
        private val onCount: (Int) -> Unit
    ) : RecyclerView.Adapter<CourierQueueAdapter.Holder>() {
        private var rows = emptyList<Order>()
        fun submit(orders: List<Order>) {
            rows = orders.filter { it.status.lowercase() in setOf("confirmed", "processing", "supplier_ordered", "shipped") }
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
                tvRowSubtitle.text = "গ্রাহক: ${order.customer_name}  ·  ${order.phone}\nঅর্ডার অবস্থা: ${formatOrderStatusLabel(order.status)}  ·  ট্র্যাকিং: ${order.courier_info?.trackingId?.ifBlank { "এখনো নেই" } ?: "এখনো নেই"}"
                ivThumb.visibility = View.GONE
                tvRowBadge.visibility = View.VISIBLE
                tvRowBadge.text = order.courier_info?.service?.ifBlank { "কুরিয়ার" } ?: "কুরিয়ার"
                tvRowBadge.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(220, 244, 235))
                tvRowBadge.setTextColor(android.graphics.Color.rgb(25, 112, 80))
                llRowActions.removeAllViews()
                val button = MaterialButton(root.context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "কুরিয়ার ও ট্র্যাকিং পরিচালনা"
                    isAllCaps = false
                    cornerRadius = (14 * root.resources.displayMetrics.density).toInt()
                    minHeight = (46 * root.resources.displayMetrics.density).toInt()
                    backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(31, 130, 91))
                    setTextColor(android.graphics.Color.WHITE)
                    setOnClickListener { onEdit(order) }
                }
                llRowActions.addView(button)
            }
        }
    }
}
