package com.mmbazaar.admin.ui.orders

import com.mmbazaar.admin.ui.AdminToast
import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.launch

/** Orders-owned refund request queue. */
class RefundManagementFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by viewModels()
    private var searchQuery = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        val adapter = RefundAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isBlank()) {
                "এখন কোনো রিফান্ড রিকোয়েস্ট নেই"
            } else {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো রিফান্ড পাওয়া যায়নি"
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "🔄 রিফান্ড রিকোয়েস্ট"
        binding.tvSecDescription.text = "রিফান্ড রিকোয়েস্ট যাচাই, অনুমোদন ও প্রত্যাখ্যান করুন"
        binding.fabAdd.visibility = View.GONE
        binding.swipeRefreshList.setOnRefreshListener { refresh() }
        binding.btnSecRefresh.setOnClickListener { refresh() }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            adapter.submit(filter(viewModel.orders.value))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.orders.collect { adapter.submit(filter(it)) }
                }
                launch {
                    viewModel.toastEvent.collect { (message, isError) ->
                        AdminToast.show(binding.root, message, isError)
                    }
                }
            }
        }
        viewModel.refreshOrdersOnly()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun filter(orders: List<Order>) = orders
        .filter { it.refund_status == "requested" }
        .filter {
            searchQuery.isBlank() ||
                it.id.contains(searchQuery, ignoreCase = true) ||
                it.customer_name.contains(searchQuery, ignoreCase = true) ||
                it.phone.contains(searchQuery)
        }

    private fun refresh() {
        binding.swipeRefreshList.isRefreshing = true
        binding.btnSecRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshOrdersOnly().join()
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun confirmRefund(order: Order, status: String) {
        val approve = status == "approved"
        AlertDialog.Builder(requireContext())
            .setTitle(if (approve) "রিফান্ড অনুমোদন" else "রিফান্ড প্রত্যাখ্যান")
            .setMessage(
                if (approve) "অর্ডার #${order.id.take(8)}-এর রিফান্ড অনুমোদন করবেন?"
                else "অর্ডার #${order.id.take(8)}-এর রিফান্ড রিকোয়েস্ট প্রত্যাখ্যান করবেন?"
            )
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                if (approve) {
                    viewModel.runTask("রিফান্ড অ্যাপ্রুভ হয়েছে", "products", "suppliers") {
                        viewModel.handleRefund(order, status)
                    }
                } else {
                    viewModel.runTask("রিফান্ড রিজেক্ট হয়েছে") {
                        viewModel.handleRefund(order, status)
                    }
                }
            }.show()
    }

    private inner class RefundAdapter(
        private val onCountChanged: (Int) -> Unit
    ) : RecyclerView.Adapter<RefundAdapter.ViewHolder>() {
        private var items = emptyList<Order>()

        fun submit(rows: List<Order>) {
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
            val order = items[position]
            with(holder.binding) {
                tvRowTitle.text = "রিফান্ড · #${order.id.take(8).uppercase()}  ·  ৳${order.total_amount.toInt()}"
                tvRowSubtitle.text = "গ্রাহক: ${order.customer_name}  ·  ${order.phone}\nরিফান্ডের কারণ: ${order.refund_reason?.ifBlank { "কারণ উল্লেখ নেই" } ?: "কারণ উল্লেখ নেই"}"
                ivThumb.visibility = View.GONE
                tvRowBadge.visibility = View.VISIBLE
                tvRowBadge.text = "রিফান্ড"
                tvRowBadge.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(252, 232, 234))
                tvRowBadge.setTextColor(android.graphics.Color.rgb(164, 59, 67))
                llRowActions.removeAllViews()
                listOf(
                    "✓ অ্যাপ্রুভ" to { confirmRefund(order, "approved") },
                    "✕ রিজেক্ট" to { confirmRefund(order, "rejected") }
                ).forEach { (label, action) ->
                    val button = MaterialButton(
                        root.context,
                        null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle
                    ).apply {
                        text = label
                        isAllCaps = false
                        cornerRadius = (13 * root.resources.displayMetrics.density).toInt()
                        minHeight = (44 * root.resources.displayMetrics.density).toInt()
                        val approve = label.contains("অ্যাপ্রুভ")
                        backgroundTintList = android.content.res.ColorStateList.valueOf(if (approve) android.graphics.Color.rgb(31, 130, 91) else android.graphics.Color.rgb(177, 55, 55))
                        setTextColor(android.graphics.Color.WHITE)
                        minWidth = 0
                        minHeight = (38 * root.resources.displayMetrics.density).toInt()
                        insetTop = 0
                        insetBottom = 0
                        setOnClickListener { action() }
                    }
                    llRowActions.addView(button, android.widget.LinearLayout.LayoutParams(-2, -2))
                }
            }
        }
    }
}
