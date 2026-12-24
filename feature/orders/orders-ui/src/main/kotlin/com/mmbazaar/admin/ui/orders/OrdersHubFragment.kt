package com.mmbazaar.admin.ui.orders

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mmbazaar.admin.ui.AdminNavigator
import com.mmbazaar.admin.feature.orders.R
import com.mmbazaar.admin.feature.orders.databinding.FragmentOrdersHubBinding
import kotlinx.coroutines.launch

/**
 * Orders landing page. It only owns navigation and high-level counters;
 * order workflows remain in their own screens.
 */
class OrdersHubFragment : Fragment(R.layout.fragment_orders_hub) {
    private var _binding: FragmentOrdersHubBinding? = null
    private val binding get() = _binding!!
    private val viewModel: OrdersViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentOrdersHubBinding.bind(view)

        binding.btnHubAllOrders.setOnClickListener { openStatus("all") }
        binding.btnHubPending.setOnClickListener { openStatus("pending") }
        binding.btnHubProcessing.setOnClickListener { openStatus("confirmed") }
        binding.btnHubProcessingOnly.setOnClickListener { openStatus("processing") }
        binding.btnHubShipping.setOnClickListener { openStatus("supplier_ordered") }
        binding.btnHubShipped.setOnClickListener { openStatus("shipped") }
        binding.btnHubCancelled.setOnClickListener { openStatus("cancelled") }
        binding.btnHubCompleted.setOnClickListener { openStatus("delivered") }
        binding.btnHubRefunds.setOnClickListener { navigator()?.openSection("refunds") }
        binding.btnHubRefresh.setOnClickListener { refresh() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.orders.collect { orders ->
                    binding.tvHubTotalOrders.text = orders.size.toString()
                    binding.tvHubPendingOrders.text =
                        countStatus(orders, "pending").toString()
                    binding.btnHubAllOrders.text = "সকল অর্ডার (" + orders.size + ")"
                    binding.btnHubPending.text = "পেন্ডিং অর্ডার (" + countStatus(orders, "pending") + ")"
                    binding.btnHubProcessing.text = "কনফার্মড অর্ডার (" + countStatus(orders, "confirmed") + ")"
                    binding.btnHubProcessingOnly.text = "প্রসেসিং অর্ডার (" + countStatus(orders, "processing") + ")"
                    binding.btnHubShipping.text = "সাপ্লায়ার অর্ডার (" + countStatus(orders, "supplier_ordered") + ")"
                    binding.btnHubShipped.text = "শিপড অর্ডার (" + countStatus(orders, "shipped") + ")"
                    binding.btnHubCompleted.text = "ডেলিভার্ড অর্ডার (" + countStatus(orders, "delivered") + ")"
                    binding.btnHubCancelled.text = "বাতিল অর্ডার (" + countStatus(orders, "cancelled") + ")"
                }
            }
        }
        viewModel.refreshOrdersContext()
    }

    private fun countStatus(orders: List<com.mmbazaar.admin.data.model.Order>, status: String): Int =
        orders.count { it.status.equals(status, ignoreCase = true) }

    private fun openStatus(status: String) {
        navigator()?.openOrdersWithFilter(status, "orders-$status")
    }

    private fun refresh() {
        binding.btnHubRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshOrdersContext().join()
            _binding?.btnHubRefresh?.isEnabled = true
        }
    }

    private fun navigator() = activity as? AdminNavigator

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
