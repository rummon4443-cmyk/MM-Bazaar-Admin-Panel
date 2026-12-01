package com.mmbazaar.admin.ui.orders

import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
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
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.OrderItem
import com.mmbazaar.admin.databinding.FragmentOrdersBinding
import com.mmbazaar.admin.databinding.ItemOrderBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.products.ProductImageViewer
import com.mmbazaar.admin.util.AdminUtils
import coil.load
import kotlinx.coroutines.launch

class OrdersFragment : Fragment(R.layout.fragment_orders) {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentOrdersBinding.bind(view)

        val adapter = OrderAdapter(
            isFraudPhone = { phone -> viewModel.orders.value.count { it.phone == phone && it.status == "cancelled" } >= 2 },
            onDetails = { showOrderDetailDialog(it) },
            onStatusChange = { id, status ->
                viewModel.runTask("স্ট্যাটাস: $status", "orders", "products", "suppliers") {
                    viewModel.repo.updateOrderStatus(id, status)
                }
            },
            onBillClick = { AdminUtils.shareInvoiceImage(requireContext(), it, viewModel.settings.value.phone) },
            onCourierClick = { showCourierDialog(it) },
            onSupplierWaClick = { sendToSuppliers(it) },
            onImageClick = { imageUrl ->
                ProductImageViewer(requireContext()).show(imageUrl)
            }
        )

        binding.rvOrders.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvOrders.setHasFixedSize(false)
        binding.rvOrders.clipToPadding = false
        val gridPadding = (3 * resources.displayMetrics.density).toInt()
        binding.rvOrders.setPadding(gridPadding, gridPadding, gridPadding, gridPadding)
        binding.rvOrders.adapter = adapter

        val refreshOrders: () -> Unit = {
            lifecycleScope.launch {
                runCatching { viewModel.refreshTable("orders") }
                _binding?.swipeRefreshOrd?.isRefreshing = false
            }
        }
        binding.swipeRefreshOrd.setOnRefreshListener { refreshOrders() }
        binding.btnRefreshOrders.setOnClickListener { binding.swipeRefreshOrd.isRefreshing = true; refreshOrders() }

        binding.etOrderSearch.setText(viewModel.orderSearchQuery.value)
        binding.etOrderSearch.doAfterTextChanged { viewModel.orderSearchQuery.value = it?.toString().orEmpty() }

        binding.chipGroupOrderFilter.setOnCheckedStateChangeListener { _, ids ->
            viewModel.orderStatusFilter.value = when (ids.firstOrNull()) {
                R.id.chipOrdPending -> "pending"
                R.id.chipOrdConfirmed -> "confirmed"
                R.id.chipOrdProcessing -> "processing"
                R.id.chipOrdSupOrdered -> "supplier_ordered"
                R.id.chipOrdShipped -> "shipped"
                R.id.chipOrdDelivered -> "delivered"
                R.id.chipOrdCancelled -> "cancelled"
                else -> "all"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.filteredOrders.collect { adapter.submitList(it) }
            }
        }
    }

    private fun showOrderDetailDialog(o: Order) {
        val wrap = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val itemsTxt = o.items.joinToString("\n") { "• ${it.title} (${it.selectedSize}/${it.selectedColor}) x${it.qty} = ৳${(it.price * it.qty).toInt()}" }
        val timeline = o.status_history.joinToString("\n") { "✓ ${it.status} (${it.at.take(16)})" }
        val tv = TextView(requireContext()).apply {
            text = "গ্রাহক: ${o.customer_name}\nফোন: ${o.phone}\nঠিকানা: ${o.address}\n" +
                (if (o.notes.isNotBlank()) "নোট: ${o.notes}\n" else "") +
                "পেমেন্ট: ${o.payment_method} ${o.trx_id ?: ""}\n\nপণ্য:\n$itemsTxt\n\n" +
                "সাবটোটাল: ৳${o.subtotal.toInt()} | ডেলিভারি: ৳${o.delivery_charge.toInt()}\nমোট: ৳${o.total_amount.toInt()}\n\nটাইমলাইন:\n$timeline"
        }
        val etNote = EditText(requireContext()).apply { hint = "ইন্টারনাল নোট..."; setText(o.admin_note) }
        wrap.addView(tv); wrap.addView(etNote)

        AlertDialog.Builder(requireContext())
            .setTitle("অর্ডার #${o.id.take(8).uppercase()}")
            .setView(wrap)
            .setPositiveButton("নোট সেভ") { _, _ ->
                viewModel.runTask("নোট সেভ হয়েছে", "orders") { viewModel.repo.saveOrderNote(o.id, etNote.text.toString()) }
            }
            .setNeutralButton("✓ ডেলিভার্ড") { _, _ ->
                viewModel.runTask("ডেলিভার্ড হয়েছে", "orders", "products", "suppliers") { viewModel.repo.updateOrderStatus(o.id, "delivered") }
            }
            .setNegativeButton("🗑️ ডিলিট") { _, _ ->
                viewModel.runTask("অর্ডার ডিলিট হয়েছে", "orders", "products", "suppliers") { viewModel.repo.deleteFullOrder(o) }
            }
            .show()
    }

    private fun showCourierDialog(order: Order) {
        val layout = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
        val spinner = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("Steadfast", "Pathao", "RedX", "Others"))
        }
        val etTrk = EditText(requireContext()).apply { hint = "ট্র্যাকিং আইডি (যেমন: ST-982342)" }
        layout.addView(spinner); layout.addView(etTrk)

        AlertDialog.Builder(requireContext())
            .setTitle("🚚 কুরিয়ার ট্র্যাকিং এন্ট্রি")
            .setView(layout)
            .setPositiveButton("কনফার্ম") { _, _ ->
                val trk = etTrk.text.toString().trim()
                if (trk.isNotEmpty()) {
                    viewModel.runTask("কুরিয়ারে বুকড", "orders") {
                        viewModel.repo.dispatchCourier(order, spinner.selectedItem.toString(), trk)
                    }
                }
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    private fun sendToSuppliers(order: Order) {
        val suppliers = viewModel.suppliers.value.associateBy { it.id }
        val products = viewModel.products.value.associateBy { it.id }
        val grouped = order.items.groupBy { it.supplierId ?: products[it.id]?.supplier_id }
        val ready = grouped.entries.mapNotNull { (sid, items) ->
            val sup = sid?.let { suppliers[it] }
            if (sup != null && sup.whatsapp.isNotBlank()) sup to items else null
        }
        if (ready.isEmpty()) {
            viewModel.showMsg("সাপ্লায়ারের WhatsApp নম্বর দেওয়া নেই", true)
            return
        }
        viewModel.runTask("সাপ্লায়ারকে পাঠানো হয়েছে", "orders", "products", "suppliers") {
            viewModel.repo.updateOrderStatus(order.id, "supplier_ordered")
        }
        if (ready.size == 1) {
            AdminUtils.openWhatsApp(requireContext(), ready.first().first.whatsapp, buildMsg(order, ready.first().second))
        } else {
            val names = ready.map { "${it.first.name} (${it.second.size} টি পণ্য)" }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("সাপ্লায়ার নির্বাচন করুন")
                .setItems(names) { _, idx ->
                    AdminUtils.openWhatsApp(requireContext(), ready[idx].first.whatsapp, buildMsg(order, ready[idx].second))
                }.show()
        }
    }

    private fun buildMsg(o: Order, items: List<OrderItem>): String {
        val txt = items.mapIndexed { i, it ->
            "${i + 1}. ${it.title}\n   সাইজ: ${it.selectedSize.ifBlank { "নেই" }} | কালার: ${it.selectedColor.ifBlank { "নেই" }}\n   পরিমাণ: ${it.qty} টি | মূল্য: ৳${it.price.toInt()}"
        }.joinToString("\n\n")
        return "📦 নতুন অর্ডার #${o.id.take(8).uppercase()}\n👤 গ্রাহক: ${o.customer_name}\n📞 ফোন: ${o.phone}\n📍 ঠিকানা: ${o.address}\n\n🛒 পণ্য:\n$txt\n\nধন্যবাদ, MM BAZAAR।"
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

class OrderAdapter(
    private val isFraudPhone: (String) -> Boolean,
    private val onDetails: (Order) -> Unit,
    private val onStatusChange: (String, String) -> Unit,
    private val onBillClick: (Order) -> Unit,
    private val onCourierClick: (Order) -> Unit,
    private val onSupplierWaClick: (Order) -> Unit,
    private val onImageClick: (String) -> Unit
) : ListAdapter<Order, OrderAdapter.VH>(Diff) {

    inner class VH(val b: ItemOrderBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemOrderBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val o = getItem(pos)
        with(h.b) {
            tvOrderIdAmount.text = "#${o.id.take(8).uppercase()}"
            tvOrderStatus.text = when (o.status.lowercase()) {
                "pending" -> "পেন্ডিং"
                "confirmed" -> "কনফার্মড"
                "processing" -> "প্রসেসিং"
                "supplier_ordered" -> "সাপ্লায়ার"
                "shipped" -> "শিপড"
                "delivered" -> "ডেলিভার্ড"
                "cancelled" -> "বাতিল"
                else -> o.status.uppercase()
            }
            val statusColor = when (o.status.lowercase()) {
                "confirmed", "delivered" -> android.graphics.Color.rgb(57, 134, 83)
                "cancelled" -> android.graphics.Color.rgb(184, 76, 67)
                "pending" -> android.graphics.Color.rgb(193, 122, 38)
                "processing", "supplier_ordered", "shipped" -> android.graphics.Color.rgb(102, 143, 184)
                else -> android.graphics.Color.rgb(181, 138, 59)
            }
            tvOrderStatus.backgroundTintList =
                android.content.res.ColorStateList.valueOf(statusColor)

            tvCustomerInfo.text = "👤 ${o.customer_name}"
            tvCustomerPhone.text = "📞 ${o.phone.ifBlank { "নম্বর নেই" }}"
            tvOrderAddress.text = "📍 ${o.address.ifBlank { "ঠিকানা দেওয়া নেই" }}"
            tvOrderQuantity.text = "মোট ${o.items.sumOf { it.qty }} পিস"
            tvOrderTotal.text = "৳${o.total_amount.toInt()}"
            tvItemsSummary.text = o.items.joinToString("\\n") { "• ${it.title} ×${it.qty} · ৳${it.price.toInt()}" }

            val firstItem = o.items.firstOrNull()
            if (firstItem != null && firstItem.imageUrl.isNotBlank()) {
                ivOrderThumb.visibility = View.VISIBLE
                ivOrderThumb.load(firstItem.imageUrl) {
                    crossfade(true)
                    placeholder(R.drawable.ic_logo_placeholder)
                    error(R.drawable.ic_logo_placeholder)
                }
                ivOrderThumb.setOnClickListener {
                    onImageClick(firstItem.imageUrl)
                }
                ivOrderThumb.isClickable = true
                ivOrderThumb.isFocusable = true
            } else {
                ivOrderThumb.setImageResource(R.drawable.ic_logo_placeholder)
                ivOrderThumb.visibility = View.VISIBLE
                ivOrderThumb.setOnClickListener(null)
                ivOrderThumb.isClickable = false
                ivOrderThumb.isFocusable = false
            }
            tvCustomerPhone.setOnClickListener {
                val phone = o.phone.trim()
                if (phone.isNotBlank()) {
                    runCatching {
                        it.context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                    }
                }
            }
            tvFraudAlert.visibility = if (isFraudPhone(o.phone)) View.VISIBLE else View.GONE
            btnOrdDetails.setOnClickListener { onDetails(o) }
            btnOrdConfirm.setOnClickListener { onStatusChange(o.id, "confirmed") }
            btnOrdCancel.setOnClickListener { onStatusChange(o.id, "cancelled") }
            btnOrdBill.setOnClickListener { onBillClick(o) }
            btnOrdCourier.setOnClickListener { onCourierClick(o) }
            btnOrdSupplier.setOnClickListener { onSupplierWaClick(o) }
        }
    }

    companion object Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(a: Order, b: Order) = a.id == b.id
        override fun areContentsTheSame(a: Order, b: Order) = a == b
    }
}
