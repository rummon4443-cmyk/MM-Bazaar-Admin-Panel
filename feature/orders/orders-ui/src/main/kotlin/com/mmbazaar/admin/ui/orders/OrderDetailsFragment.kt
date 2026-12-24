package com.mmbazaar.admin.ui.orders

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import com.google.android.material.button.MaterialButton
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.mmbazaar.admin.domain.orders.model.Order
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch

/** Dedicated, scrollable order workspace. Data remains owned by OrdersViewModel. */
class OrderDetailsFragment : Fragment() {
    private val ordersViewModel: OrdersViewModel by viewModels()
    private var orderId: String = ""
    private var detailsContent: LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orderId = arguments?.getString(ARG_ORDER_ID).orEmpty()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            ordersViewModel.refreshOrderDetailsContext().join()
            val content = detailsContent ?: return@launch
            content.removeAllViews()
            val order = ordersViewModel.orders.value.firstOrNull { it.id == orderId }
            if (order == null) {
                content.addView(section("অর্ডার পাওয়া যায়নি", "অর্ডারটি পাওয়া যায়নি। তালিকা রিফ্রেশ করে আবার চেষ্টা করুন।"))
            } else {
                renderOrder(content, order)
            }
        }
    }

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val context = requireContext()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(239, 244, 250))
            setPadding(dp(16), dp(14), dp(16), dp(24))
        }
        val top = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = actionButton("← ফিরে যান") { requireActivity().onBackPressedDispatcher.onBackPressed() }
        val title = TextView(context).apply { text = "অর্ডার বিস্তারিত"; textSize = 22f; setTextColor(Color.rgb(25, 39, 58)); setPadding(dp(10), 0, 0, 0); setTypeface(typeface, android.graphics.Typeface.BOLD) }
        top.addView(back, LinearLayout.LayoutParams(-2, -2))
        top.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(top)

        val scroll = ScrollView(context).apply { isFillViewport = true }
        val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(14), 0, dp(24)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        detailsContent = content
        content.addView(section("অর্ডার লোড হচ্ছে", "অর্ডারের তথ্য সংগ্রহ করা হচ্ছে..."))
        return root
    }

    private fun renderOrder(content: LinearLayout, order: Order) {
        val shortId = order.id.take(8).uppercase()
        val payment = when (order.payment_method.lowercase()) {
            "cod", "cash_on_delivery" -> "ক্যাশ অন ডেলিভারি (COD)"
            "bkash" -> "বিকাশ"
            "nagad" -> "নগদ"
            "rocket" -> "রকেট"
            "online" -> "অনলাইন পেমেন্ট"
            else -> order.payment_method.ifBlank { "উল্লেখ নেই" }
        }
        content.addView(section(
            "অর্ডার #$shortId",
            "স্ট্যাটাস: ${statusLabel(order.status)}\nতারিখ: ${order.created_at.take(16).replace('T', ' ')}\nপেমেন্ট: $payment\nমোট পিস: ${order.items.sumOf { it.qty }}\nসর্বমোট: ৳${order.total_amount.toInt()}"
        ))
        content.addView(section(
            "গ্রাহকের তথ্য",
            "নাম: ${order.customer_name}\nফোন: ${order.phone.ifBlank { "নম্বর নেই" }}\nঠিকানা: ${order.address.ifBlank { "ঠিকানা দেওয়া নেই" }}${if (order.notes.isNotBlank()) "\nগ্রাহকের নোট: ${order.notes}" else ""}"
        ))
        val itemText = order.items.mapIndexed { index, item ->
            "${index + 1}. ${item.title}\nভ্যারিয়েন্ট: ${item.selectedSize.ifBlank { "নেই" }} / ${item.selectedColor.ifBlank { "নেই" }}\nপরিমাণ: ${item.qty}\nবিক্রয়: ৳${(item.price * item.qty).toInt()}\nক্রয়: ${if (item.purchasePrice > 0.0) "৳${(item.purchasePrice * item.qty).toInt()}" else "তথ্য নেই"}"
        }.joinToString("\n\n").ifBlank { "কোনো পণ্য পাওয়া যায়নি" }
        content.addView(section("অর্ডারের পণ্য", itemText))
        val purchaseItems = order.items.filter { it.purchasePrice > 0 && it.qty > 0 }
        val missing = order.items.count { it.purchasePrice <= 0 && it.qty > 0 }
        val purchaseTotal = purchaseItems.sumOf { it.purchasePrice * it.qty }
        content.addView(section(
            "পেমেন্ট ও হিসাব",
            "সাবটোটাল: ৳${order.subtotal.toInt()}\nডেলিভারি চার্জ: ৳${order.delivery_charge.toInt()}\nসর্বমোট: ৳${order.total_amount.toInt()}\nট্রানজেকশন ID: ${order.trx_id ?: "প্রযোজ্য নয়"}\nমোট ক্রয়মূল্য: ৳${purchaseTotal.toInt()}${if (missing > 0) "\n$missing টি পণ্যের ক্রয়মূল্য পাওয়া যায়নি" else ""}"
        ))
        if (!order.refund_status.isNullOrBlank() || !order.refund_reason.isNullOrBlank()) {
            content.addView(section(
                "রিটার্ন / রিফান্ড",
                "অবস্থা: ${refundLabel(order.refund_status)}\nকারণ: ${order.refund_reason ?: "কারণ উল্লেখ নেই"}"
            ))
        }
        val history = (listOf("অর্ডার তৈরি · ${order.created_at.take(16).replace('T', ' ')}") +
            order.status_history.map { "${statusLabel(it.status)} · ${it.at.take(16).replace('T', ' ')}${if (it.by.isNotBlank()) " · ${it.by}" else ""}" })
            .joinToString("\n")
        content.addView(section("অর্ডার টাইমলাইন", history))
        order.courier_info?.let { info ->
            content.addView(section("কুরিয়ার ও ট্র্যাকিং", "সার্ভিস: ${info.service}\nট্র্যাকিং ID: ${info.trackingId}"))
        }

        val noteCard = MaterialCardView(requireContext()).apply {
            radius = dp(20).toFloat(); cardElevation = dp(3).toFloat(); setCardBackgroundColor(Color.WHITE)
            strokeWidth = dp(1); setStrokeColor(Color.rgb(213, 224, 238))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(13) }
        }
        val noteBox = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        noteBox.addView(heading("অ্যাডমিনের অভ্যন্তরীণ নোট"))
        val noteLayout = TextInputLayout(requireContext()).apply { hint = "শুধু অ্যাডমিনের জন্য"; boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) } }
        val noteInput = EditText(requireContext()).apply { setText(order.admin_note); minLines = 3; maxLines = 6; gravity = Gravity.TOP }
        noteLayout.addView(noteInput); noteBox.addView(noteLayout); noteCard.addView(noteBox); content.addView(noteCard)
        val saveNote = actionButton("নোট সেভ করুন", filled = true) {
            val note = noteInput.text?.toString()?.trim().orEmpty()
            ordersViewModel.runTask("অ্যাডমিন নোট সেভ হয়েছে", "orders") { ordersViewModel.saveOrderNote(order.id, note) }
        }
        content.addView(saveNote, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        val invoice = actionButton("বিল / ইনভয়েস শেয়ার") {
            AdminUtils.shareInvoiceImage(requireContext(), order.toLegacyCoreOrder(), ordersViewModel.settings.value.phone)
        }
        content.addView(invoice, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        if (!order.status.equals("delivered", true) && !order.status.equals("cancelled", true)) {
            val cancel = actionButton("কারণসহ অর্ডার বাতিল", textColor = Color.rgb(177, 45, 45)) {
                showCancellationDialog(order)
            }
            content.addView(cancel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        if (!order.status.equals("delivered", true) && !order.status.equals("cancelled", true)) {
            val delivered = actionButton("ডেলিভার্ড হিসেবে চিহ্নিত করুন", filled = true, fillColor = Color.rgb(31, 130, 91)) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("ডেলিভারি সম্পন্ন হয়েছে?")
                    .setMessage("অর্ডার #$shortId ডেলিভার্ড হিসেবে আপডেট হবে।")
                    .setNegativeButton("ফিরে যান", null)
                    .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                        ordersViewModel.runTask("অর্ডার ডেলিভার্ড হিসেবে আপডেট হয়েছে", "orders") {
                            ordersViewModel.updateOrderStatus(order.id, "delivered")
                        }
                    }.show()
            }
            content.addView(delivered, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun actionButton(
        label: String,
        filled: Boolean = false,
        fillColor: Int? = null,
        textColor: Int? = null,
        onClick: () -> Unit
    ) = MaterialButton(
        requireContext(),
        null,
        if (filled) com.google.android.material.R.attr.materialButtonStyle
        else com.google.android.material.R.attr.materialButtonOutlinedStyle
    ).apply {
        text = label
        isAllCaps = false
        minHeight = dp(50)
        insetTop = 0
        insetBottom = 0
        cornerRadius = dp(14)
        textColor?.let { setTextColor(it) }
        fillColor?.let { backgroundTintList = android.content.res.ColorStateList.valueOf(it) }
        setOnClickListener { onClick() }
    }

    private fun section(title: String, body: String): View {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat(); cardElevation = dp(2).toFloat(); setCardBackgroundColor(Color.WHITE)
            strokeWidth = dp(1); setStrokeColor(Color.rgb(216, 226, 239))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
        }
        val box = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(16), dp(17), dp(17)) }
        box.addView(View(requireContext()).apply {
            setBackgroundColor(Color.rgb(48, 104, 157))
            layoutParams = LinearLayout.LayoutParams(-1, dp(3)).apply { bottomMargin = dp(10) }
        })
        box.addView(heading(title))
        box.addView(TextView(requireContext()).apply {
            text = body; textSize = 14f; setTextColor(Color.rgb(65, 73, 84)); setLineSpacing(dp(3).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) }
        })
        card.addView(box)
        return card
    }

    private fun heading(value: String) = TextView(requireContext()).apply {
        text = value; textSize = 16f; setTextColor(Color.rgb(25, 54, 86)); setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.rgb(235, 242, 250))
            cornerRadius = dp(10).toFloat()
        }
    }

    private fun showCancellationDialog(order: Order) {
        val input = TextInputEditText(requireContext()).apply { hint = "অর্ডার বাতিলের কারণ লিখুন"; minLines = 2; maxLines = 4 }
        val wrap = TextInputLayout(requireContext()).apply {
            hint = "বাতিলের কারণ"; boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            addView(input); setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("অর্ডার বাতিল করবেন?")
            .setMessage("বাতিলের কারণ অ্যাডমিন নোটে সংরক্ষিত হবে।")
            .setView(wrap).setNegativeButton("ফিরে যান", null)
            .setPositiveButton("বাতিল নিশ্চিত করুন", null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = input.text?.toString()?.trim().orEmpty()
                if (reason.isBlank()) wrap.error = "বাতিলের কারণ লিখুন" else {
                    dialog.dismiss()
                    ordersViewModel.runTask("অর্ডার বাতিল হয়েছে", "orders", "products", "suppliers") {
                        val note = listOf(order.admin_note.trim(), "বাতিলের কারণ: $reason").filter { it.isNotBlank() }.joinToString("\n")
                        ordersViewModel.saveOrderNote(order.id, note)
                        ordersViewModel.updateOrderStatus(order.id, "cancelled")
                    }
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        }
        dialog.show()
    }

    private fun refundLabel(status: String?): String = when (status?.lowercase()) {
        "requested" -> "রিফান্ড রিকোয়েস্ট"
        "approved" -> "রিফান্ড অনুমোদিত"
        "rejected" -> "রিফান্ড প্রত্যাখ্যাত"
        "completed" -> "রিফান্ড সম্পন্ন"
        null, "" -> "কোনো রিফান্ড রেকর্ড নেই"
        else -> status
    }
    private fun statusLabel(status: String) = when (status.lowercase()) {
        "pending" -> "পেন্ডিং"; "confirmed" -> "কনফার্মড"; "processing" -> "প্রসেসিং"
        "supplier_ordered" -> "সাপ্লায়ার অর্ডার"; "shipped" -> "শিপড"; "delivered" -> "ডেলিভার্ড"
        "cancelled" -> "বাতিল"; else -> status.uppercase()
    }

    companion object {
        private const val ARG_ORDER_ID = "order_details_id"
        fun newInstance(orderId: String) = OrderDetailsFragment().apply {
            arguments = Bundle().apply { putString(ARG_ORDER_ID, orderId) }
        }
    }

    override fun onDestroyView() {
        detailsContent = null
        super.onDestroyView()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
