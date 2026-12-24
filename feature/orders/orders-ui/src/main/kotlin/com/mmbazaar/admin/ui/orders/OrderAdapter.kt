package com.mmbazaar.admin.ui.orders

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.mmbazaar.admin.presentation.R as CoreR
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.feature.orders.databinding.ItemOrderBinding

class OrderAdapter(
    private val isFraudPhone: (String) -> Boolean,
    private val onDetails: (Order) -> Unit,
    private val onStatusChange: (String, String) -> Unit,
    private val onBillClick: (Order) -> Unit,
    private val onCourierClick: (Order) -> Unit,
    private val onSupplierWaClick: (Order) -> Unit,
    private val onImageClick: (String) -> Unit,
    private val onSelectionChanged: (Set<String>) -> Unit,
    private val sourceLabel: (Order) -> String,
    private val supplierStatusLabel: (String) -> String
) : ListAdapter<Order, OrderAdapter.VH>(Diff) {

    private val selectedIds = linkedSetOf<String>()
    private var supplierStates: Map<String, SupplierFulfillmentUiState> = emptyMap()

    fun setSelectedIds(ids: Set<String>) {
        selectedIds.clear()
        selectedIds.addAll(ids)
        notifyDataSetChanged()
    }

    fun setSupplierFulfillmentStates(states: Map<String, SupplierFulfillmentUiState>) {
        supplierStates = states
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemOrderBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemOrderBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) {
        val o = getItem(pos)
        with(h.b) {
            cbOrderSelect.setOnCheckedChangeListener(null)
            cbOrderSelect.isChecked = o.id in selectedIds
            cbOrderSelect.setOnCheckedChangeListener { _, checked ->
                if (checked) selectedIds.add(o.id) else selectedIds.remove(o.id)
                onSelectionChanged(selectedIds.toSet())
            }
            tvOrderIdAmount.text = "#${o.id.take(8).uppercase()}"
            tvOrderSource.text = "Source: ${sourceLabel(o)}"
            val supplierState = supplierStates[o.id]
            val supplierStatus = when {
                supplierState == null || supplierState.isLoading -> "যাচাই হচ্ছে"
                supplierState.error != null -> "লোড হয়নি"
                else -> supplierStatusLabel(supplierState.status)
            }
            tvSupplierStatus.text = "Supplier: $supplierStatus"
            tvSupplierSync.text = when {
                supplierState == null || supplierState.isLoading -> "Supplier sync: অপেক্ষমাণ"
                supplierState.error != null -> "Supplier sync: ব্যর্থ"
                supplierState.status == "not_applicable" -> "Supplier sync: প্রযোজ্য নয়"
                supplierState.updatedAt.isBlank() -> "Supplier sync: এখনো রেকর্ড নেই"
                else -> "Supplier sync: ${supplierState.updatedAt.take(16).replace('T', ' ')}"
            }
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
            val paymentLabel = when (o.payment_method.lowercase()) {
                "cod", "cash_on_delivery" -> "COD"
                "bkash" -> "বিকাশ"
                "nagad" -> "নগদ"
                "rocket" -> "রকেট"
                "online" -> "অনলাইন"
                else -> o.payment_method.ifBlank { "উল্লেখ নেই" }
            }
            val orderDateLabel = o.created_at.take(16).replace('T', ' ').ifBlank { "সময় নেই" }
            val missingCostCount = o.items.count { it.purchasePrice <= 0.0 && it.qty > 0 }
            val purchaseTotal = o.items.filter { it.purchasePrice > 0.0 && it.qty > 0 }.sumOf { it.purchasePrice * it.qty }
            tvOrderDatePayment.text = "🕒 $orderDateLabel   ·   💳 $paymentLabel"
            tvOrderCost.text = if (missingCostCount == 0) {
                "📥 মোট পণ্য ক্রয়মূল্য: ৳${purchaseTotal.toInt()}"
            } else {
                "📥 পণ্য ক্রয়মূল্য: ৳${purchaseTotal.toInt()} · $missingCostCount টি পণ্যের তথ্য নেই"
            }
            tvItemsSummary.text = o.items.joinToString("\n") {
                val cost = if (it.purchasePrice > 0.0) " · ক্রয় ৳${it.purchasePrice.toInt()}" else " · ক্রয়মূল্য নেই"
                "• ${it.title} ×${it.qty} · বিক্রয় ৳${it.price.toInt()}$cost"
            }

            val firstItem = o.items.firstOrNull()
            if (firstItem != null && firstItem.imageUrl.isNotBlank()) {
                ivOrderThumb.visibility = View.VISIBLE
                ivOrderThumb.load(firstItem.imageUrl) {
                    crossfade(true)
                    placeholder(CoreR.drawable.ic_logo_placeholder)
                    error(CoreR.drawable.ic_logo_placeholder)
                }
                ivOrderThumb.setOnClickListener {
                    onImageClick(firstItem.imageUrl)
                }
                ivOrderThumb.isClickable = true
                ivOrderThumb.isFocusable = true
            } else {
                ivOrderThumb.setImageResource(CoreR.drawable.ic_logo_placeholder)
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
