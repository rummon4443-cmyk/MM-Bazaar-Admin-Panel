package com.mmbazaar.admin.ui.orders

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.AdapterView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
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
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class OrdersFragment : Fragment(R.layout.fragment_orders) {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val selectedOrderIds = linkedSetOf<String>()
    private var currentVisibleOrders: List<Order> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentOrdersBinding.bind(view)

        val adapter = OrderAdapter(
            isFraudPhone = { phone -> viewModel.orders.value.count { it.phone == phone && it.status == "cancelled" } >= 2 },
            onDetails = { showOrderDetailDialog(it) },
            onStatusChange = { id, status -> confirmStatusChange(id, status) },
            onBillClick = { AdminUtils.shareInvoiceImage(requireContext(), it, viewModel.settings.value.phone) },
            onCourierClick = { showCourierDialog(it) },
            onSupplierWaClick = { sendToSuppliers(it) },
            onImageClick = { imageUrl ->
                ProductImageViewer(requireContext()).show(imageUrl)
            },
            onSelectionChanged = { ids ->
                selectedOrderIds.clear()
                selectedOrderIds.addAll(ids)
                updateSelectionUi()
            }
        )

        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.setHasFixedSize(false)
        binding.rvOrders.clipToPadding = false
        val listPadding = dp(3)
        binding.rvOrders.setPadding(listPadding, listPadding, listPadding, listPadding)
        binding.rvOrders.adapter = adapter

        val refreshOrders: () -> Unit = {
            lifecycleScope.launch {
                runCatching { viewModel.refreshTable("orders") }
                    .onFailure { viewModel.showMsg("অর্ডার রিফ্রেশ ব্যর্থ: ${it.message}", true) }
                _binding?.swipeRefreshOrd?.isRefreshing = false
            }
        }
        binding.swipeRefreshOrd.setOnRefreshListener { refreshOrders() }
        binding.btnRefreshOrders.setOnClickListener { binding.swipeRefreshOrd.isRefreshing = true; refreshOrders() }

        binding.etOrderSearch.setText(viewModel.orderSearchQuery.value)
        binding.etOrderSearch.doAfterTextChanged { viewModel.orderSearchQuery.value = it?.toString().orEmpty() }

        binding.spOrderSort.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item,
            listOf("নতুন অর্ডার আগে", "পুরোনো অর্ডার আগে", "সর্বোচ্চ মূল্য", "সর্বনিম্ন মূল্য"))
        binding.spOrderPaymentFilter.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item,
            listOf("সব পেমেন্ট", "COD", "অনলাইন"))
        binding.spOrderDateFilter.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item,
            listOf("সব তারিখ", "আজকের অর্ডার", "শেষ ৭ দিন", "এই মাস"))

        binding.spOrderSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { renderVisibleOrders() }
        }
        binding.spOrderPaymentFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { renderVisibleOrders() }
        }
        binding.spOrderDateFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { renderVisibleOrders() }
        }
        binding.btnSelectAllOrders.setOnClickListener {
            val visibleIds = currentVisibleOrders.map { it.id }
            if (visibleIds.isNotEmpty() && visibleIds.all { it in selectedOrderIds }) selectedOrderIds.removeAll(visibleIds.toSet())
            else selectedOrderIds.addAll(visibleIds)
            adapter.setSelectedIds(selectedOrderIds)
            updateSelectionUi()
        }
        binding.btnBulkOrderAction.setOnClickListener { showBulkStatusDialog() }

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
                viewModel.filteredOrders.collect { orders ->
                    val allOrders = viewModel.orders.value
                    binding.tvOrdersTotalStat.text = allOrders.size.toString()
                    binding.tvOrdersPendingStat.text = allOrders.count { it.status == "pending" }.toString()
                    val salesTotal = allOrders.filter { it.status !in listOf("cancelled", "refunded") }.sumOf { it.total_amount }
                    binding.tvOrdersSalesStat.text = "৳${salesTotal.toInt()}"
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    binding.tvOrdersTodayStat.text = "আজ: ${allOrders.count { it.created_at.startsWith(todayKey) }} অর্ডার"
                    selectedOrderIds.retainAll(viewModel.orders.value.map { it.id }.toSet())
                    renderVisibleOrders(orders)
                    adapter.setSelectedIds(selectedOrderIds)
                    updateSelectionUi()
                }
            }
        }
    }

    private fun renderVisibleOrders(source: List<Order> = viewModel.filteredOrders.value) {
        val paymentMode = binding.spOrderPaymentFilter.selectedItemPosition
        val dateMode = binding.spOrderDateFilter.selectedItemPosition
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = dateFormat.format(Date())
        val weekStart = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
        val weekStartText = dateFormat.format(weekStart.time)
        val currentMonth = today.take(7)
        val filtered = source.filter { order ->
            val method = order.payment_method.lowercase()
            val paymentMatches = when (paymentMode) {
                1 -> method.contains("cod") || method.contains("cash")
                2 -> !(method.contains("cod") || method.contains("cash"))
                else -> true
            }
            val orderDate = order.created_at.take(10)
            val dateMatches = when (dateMode) {
                1 -> orderDate == today
                2 -> orderDate >= weekStartText && orderDate <= today
                3 -> orderDate.startsWith(currentMonth)
                else -> true
            }
            paymentMatches && dateMatches
        }
        currentVisibleOrders = when (binding.spOrderSort.selectedItemPosition) {
            1 -> filtered.sortedBy { it.created_at }
            2 -> filtered.sortedByDescending { it.total_amount }
            3 -> filtered.sortedBy { it.total_amount }
            else -> filtered.sortedByDescending { it.created_at }
        }
        binding.tvOrderResultsCount.text = "${currentVisibleOrders.size} টি"
        binding.tvOrdersEmpty.visibility = if (currentVisibleOrders.isEmpty()) View.VISIBLE else View.GONE
        (binding.rvOrders.adapter as? OrderAdapter)?.submitList(currentVisibleOrders)
    }

    private fun updateSelectionUi() {
        _binding ?: return
        binding.tvSelectedOrdersCount.text = "${selectedOrderIds.size} টি নির্বাচিত"
        binding.btnBulkOrderAction.isEnabled = selectedOrderIds.isNotEmpty()
        binding.btnSelectAllOrders.text = if (currentVisibleOrders.isNotEmpty() && currentVisibleOrders.all { it.id in selectedOrderIds }) "নির্বাচন বাতিল" else "সব নির্বাচন"
    }

    private fun showBulkStatusDialog() {
        val ids = selectedOrderIds.toList()
        if (ids.isEmpty()) return
        val labels = arrayOf("কনফার্মড", "প্রসেসিং", "সাপ্লায়ার অর্ডার", "শিপড", "ডেলিভার্ড", "বাতিল")
        val statuses = arrayOf("confirmed", "processing", "supplier_ordered", "shipped", "delivered", "cancelled")
        MaterialAlertDialogBuilder(requireContext()).setTitle("${ids.size} টি অর্ডারের স্ট্যাটাস পরিবর্তন")
            .setItems(labels) { _, which -> if (statuses[which] == "cancelled") showBulkCancellationReason(ids) else confirmBulkStatus(ids, statuses[which], "") }
            .setNegativeButton("বন্ধ", null).show()
    }

    private fun showBulkCancellationReason(ids: List<String>) {
        val input = TextInputEditText(requireContext()).apply { hint = "বাতিলের কারণ লিখুন"; minLines = 2; maxLines = 4 }
        val wrap = TextInputLayout(requireContext()).apply { hint = "Cancellation reason"; boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE; addView(input); setPadding(dp(18), dp(8), dp(18), dp(4)) }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle("বাতিলের কারণ")
            .setMessage("${ids.size} টি নির্বাচিত অর্ডারের জন্য একই কারণ সংরক্ষণ হবে.")
            .setView(wrap).setNegativeButton("ফিরে যান", null).setPositiveButton("পরবর্তী", null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val reason = input.text?.toString()?.trim().orEmpty()
            if (reason.isBlank()) wrap.error = "বাতিলের কারণ লিখুন" else { dialog.dismiss(); confirmBulkStatus(ids, "cancelled", reason) }
        } }
        dialog.show()
    }

    private fun confirmBulkStatus(ids: List<String>, status: String, reason: String) {
        MaterialAlertDialogBuilder(requireContext()).setTitle("Bulk update নিশ্চিত করবেন?")
            .setMessage("${ids.size} টি অর্ডার ${statusLabel(status)} হিসেবে আপডেট হবে।")
            .setNegativeButton("না", null).setPositiveButton("নিশ্চিত করুন") { _, _ ->
                selectedOrderIds.clear()
                (binding.rvOrders.adapter as? OrderAdapter)?.setSelectedIds(emptySet())
                updateSelectionUi()
                viewLifecycleOwner.lifecycleScope.launch {
                    var updatedCount = 0
                    val failedIds = mutableListOf<String>()
                    ids.forEach { id ->
                        try {
                            if (status == "cancelled" && reason.isNotBlank()) {
                                val oldNote = viewModel.orders.value.firstOrNull { it.id == id }?.admin_note.orEmpty()
                                val newNote = listOf(oldNote, "বাতিলের কারণ: $reason").filter { it.isNotBlank() }.joinToString("\n")
                                viewModel.repo.saveOrderNote(id, newNote)
                            }
                            viewModel.repo.updateOrderStatus(id, status)
                            updatedCount++
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            failedIds.add(id.take(8).uppercase())
                        }
                    }
                    listOf("orders", "products", "suppliers").forEach { table ->
                        runCatching { viewModel.refreshTable(table) }
                    }
                    if (failedIds.isEmpty()) {
                        viewModel.showMsg("$updatedCount টি অর্ডার সফলভাবে আপডেট হয়েছে")
                    } else {
                        viewModel.showMsg("$updatedCount টি আপডেট হয়েছে, ${failedIds.size} টি ব্যর্থ (#${failedIds.joinToString(", #")})", true)
                    }
                }
            }.show()
    }

    private fun showOrderDetailDialog(o: Order) {
        val scroll = ScrollView(requireContext()).apply { isFillViewport = true }
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(8))
        }
        scroll.addView(content)

        val shortId = o.id.take(8).uppercase()
        content.addView(dialogSection(
            "অর্ডার #" + shortId,
            "বর্তমান অবস্থা: " + statusLabel(o.status) +
                "\nমোট পরিমাণ: " + o.items.sumOf { it.qty } + " পিস\nসর্বমোট: ৳" + o.total_amount.toInt(),
            true
        ))
        content.addView(dialogSection(
            "গ্রাহকের তথ্য",
            "নাম: " + o.customer_name + "\nফোন: " + o.phone + "\nঠিকানা: " + o.address +
                (if (o.notes.isNotBlank()) "\nগ্রাহকের নোট: " + o.notes else "")
        ))
        val itemsTxt = o.items.mapIndexed { index, item ->
            (index + 1).toString() + ". " + item.title + "\n   " +
                item.selectedSize.ifBlank { "সাইজ নেই" } + " / " +
                item.selectedColor.ifBlank { "রং নেই" } + " · " + item.qty +
                " পিস × ৳" + item.price.toInt() + " = ৳" + (item.price * item.qty).toInt()
        }.joinToString("\n\n")
        content.addView(dialogSection("অর্ডারের পণ্য", itemsTxt.ifBlank { "কোনো পণ্য পাওয়া যায়নি" }))
        content.addView(dialogSection(
            "পেমেন্ট ও হিসাব",
            "পেমেন্ট পদ্ধতি: " + o.payment_method +
                "\nট্রানজেকশন আইডি: " + (o.trx_id ?: "প্রযোজ্য নয়") +
                "\nসাবটোটাল: ৳" + o.subtotal.toInt() +
                "\nডেলিভারি চার্জ: ৳" + o.delivery_charge.toInt() +
                "\nসর্বমোট: ৳" + o.total_amount.toInt()
        ))
        val createdLine = if (o.created_at.isNotBlank()) "• অর্ডার তৈরি · ${o.created_at.take(16).replace('T', ' ')}" else ""
        val historyLines = o.status_history.map {
            "✓ " + statusLabel(it.status) + " · " + it.at.take(16).replace('T', ' ') + (if (it.by.isNotBlank()) " · ${it.by}" else "")
        }
        val timeline = (listOf(createdLine).filter { it.isNotBlank() } + historyLines).joinToString("\n")
            .ifBlank { "এখনো কোনো স্ট্যাটাস ইতিহাস নেই" }
        content.addView(dialogSection("অর্ডার টাইমলাইন", timeline))

        val supplierFulfillmentButton = Button(requireContext()).apply {
            text = "সাপ্লায়ার অর্ডার / ট্র্যাকিং পরিচালনা"
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            setOnClickListener { showSupplierFulfillmentDialog(o) }
        }
        content.addView(supplierFulfillmentButton)


        val noteWrap = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(13))
            background = roundedBackground(Color.WHITE, dp(14), Color.rgb(224, 215, 198))
        }
        noteWrap.addView(dialogHeading("অ্যাডমিনের অভ্যন্তরীণ নোট"))
        val noteInput = TextInputLayout(requireContext()).apply {
            hint = "শুধু অ্যাডমিনের জন্য নোট লিখুন"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
        }
        val etNote = TextInputEditText(requireContext()).apply {
            setText(o.admin_note)
            minLines = 2
            maxLines = 4
            textSize = 13f
            gravity = android.view.Gravity.TOP
        }
        noteInput.addView(etNote)
        noteWrap.addView(noteInput)
        content.addView(noteWrap)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("অর্ডার ব্যবস্থাপনা")
            .setView(scroll)
            .setPositiveButton("নোট সেভ") { _, _ ->
                viewModel.runTask("অ্যাডমিন নোট সেভ হয়েছে", "orders") {
                    viewModel.repo.saveOrderNote(o.id, etNote.text?.toString().orEmpty().trim())
                }
            }
            .setNeutralButton("✓ ডেলিভার্ড") { _, _ ->
                confirmStatusChange(o.id, "delivered")
            }
            .setNegativeButton("ডিলিট") { _, _ ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("অর্ডার স্থায়ীভাবে ডিলিট করবেন?")
                    .setMessage("অর্ডার #" + shortId + " এবং এর সংশ্লিষ্ট তথ্য মুছে যাবে। এই কাজটি ফিরিয়ে আনা যাবে না।")
                    .setNegativeButton("না, রাখুন", null)
                    .setPositiveButton("হ্যাঁ, ডিলিট করুন") { _, _ ->
                        viewModel.runTask("অর্ডার ডিলিট হয়েছে", "orders", "products", "suppliers") {
                            viewModel.repo.deleteFullOrder(o)
                        }
                    }
                    .show()
            }
            .show()
    }


    private fun showSupplierFulfillmentDialog(order: Order) {
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = runCatching { viewModel.repo.fetchSupplierFulfillment(order.id) }
                .getOrElse {
                    viewModel.showMsg("সাপ্লায়ার তথ্য লোড হয়নি: ${it.message}", true)
                    return@launch
                }
            val content = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(4))
            }
            fun field(label: String, value: String, singleLine: Boolean = true): TextInputEditText {
                val wrap = TextInputLayout(requireContext()).apply {
                    hint = label
                    boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
                    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) }
                }
                val edit = TextInputEditText(requireContext()).apply {
                    setText(value)
                    textSize = 14f
                    if (singleLine) setSingleLine(true) else { minLines = 2; maxLines = 4 }
                }
                wrap.addView(edit)
                content.addView(wrap)
                return edit
            }
            content.addView(dialogSection("ম্যানুয়াল সাপ্লায়ার প্রসেস", "ResellHat-এ অর্ডারটি নিজে প্লেস করার পর Order ID ও অবস্থা এখানে সংরক্ষণ করুন। এই ফর্ম কোনো supplier API-তে অর্ডার পাঠায় না।"))
            val etOrderId = field("সাপ্লায়ার অর্ডার ID", saved["supplier_order_id"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val statuses = listOf("not_ordered", "ordered", "processing", "shipped", "delivered", "cancelled", "returned")
            val labels = listOf("এখনো অর্ডার করা হয়নি", "অর্ডার করা হয়েছে", "প্রসেসিং", "শিপড", "ডেলিভার্ড", "বাতিল", "রিটার্ন")
            val spinner = Spinner(requireContext()).apply {
                adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)
                val savedStatus = saved["supplier_order_status"]?.jsonPrimitive?.contentOrNull ?: "not_ordered"
                setSelection(statuses.indexOf(savedStatus).coerceAtLeast(0))
            }
            content.addView(dialogHeading("সাপ্লায়ার অর্ডারের অবস্থা"))
            content.addView(spinner)
            val etCourier = field("সাপ্লায়ার কুরিয়ার", saved["supplier_courier"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val etTracking = field("সাপ্লায়ার ট্র্যাকিং ID", saved["supplier_tracking_id"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val etNote = field("অভ্যন্তরীণ নোট / বাতিল বা রিটার্নের কারণ", saved["supplier_order_note"]?.jsonPrimitive?.contentOrNull.orEmpty(), false)
            val dialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle("সাপ্লায়ার Fulfillment")
                .setView(ScrollView(requireContext()).apply { addView(content) })
                .setPositiveButton("তথ্য সেভ", null)
                .setNegativeButton("বন্ধ", null)
                .create()
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val orderId = etOrderId.text?.toString()?.trim().orEmpty()
                    val status = statuses[spinner.selectedItemPosition]
                    if (status != "not_ordered" && orderId.isBlank()) {
                        etOrderId.error = "সাপ্লায়ার অর্ডার ID লিখুন"
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    viewModel.runTask("সাপ্লায়ার fulfillment তথ্য সেভ হয়েছে", "orders") {
                        viewModel.repo.saveSupplierFulfillment(
                            order.id, orderId, status,
                            etCourier.text?.toString()?.trim().orEmpty(),
                            etTracking.text?.toString()?.trim().orEmpty(),
                            etNote.text?.toString()?.trim().orEmpty()
                        )
                    }
                }
            }
            dialog.show()
        }
    }

    private fun showCourierDialog(order: Order) {
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        content.addView(dialogSection(
            "কুরিয়ার বুকিং",
            "অর্ডার #" + order.id.take(8).uppercase() + " এর কুরিয়ার ও ট্র্যাকিং তথ্য দিন।"
        ))
        content.addView(dialogHeading("কুরিয়ার সার্ভিস"))
        val spinner = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                listOf("Steadfast", "Pathao", "RedX", "Others")
            )
            layoutParams = LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(5) }
            val savedService = order.courier_info?.service.orEmpty()
            val savedIndex = listOf("Steadfast", "Pathao", "RedX", "Others").indexOfFirst { it.equals(savedService, true) }
            if (savedIndex >= 0) setSelection(savedIndex)
        }
        content.addView(spinner)

        val trackingLayout = TextInputLayout(requireContext()).apply {
            hint = "ট্র্যাকিং আইডি"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        val etTrk = TextInputEditText(requireContext()).apply {
            hint = "যেমন: ST-982342"
            setText(order.courier_info?.trackingId.orEmpty())
            setSingleLine(true)
            textSize = 14f
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        trackingLayout.addView(etTrk)
        content.addView(trackingLayout)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("🚚 কুরিয়ার ট্র্যাকিং")
            .setView(content)
            .setPositiveButton("বুকিং নিশ্চিত করুন", null)
            .setNegativeButton("বাতিল", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val trackingId = etTrk.text?.toString()?.trim().orEmpty()
                if (trackingId.isBlank()) {
                    trackingLayout.error = "ট্র্যাকিং আইডি লিখুন"
                    etTrk.requestFocus()
                } else {
                    trackingLayout.error = null
                    dialog.dismiss()
                    viewModel.runTask("কুরিয়ারে বুকিং তথ্য সেভ হয়েছে", "orders") {
                        viewModel.repo.dispatchCourier(order, spinner.selectedItem.toString(), trackingId)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmStatusChange(orderId: String, status: String) {
        val order = viewModel.orders.value.firstOrNull { it.id == orderId } ?: return
        val isCancel = status == "cancelled"
        if (isCancel) { showCancellationReasonDialog(order); return }
        val title = if (status == "delivered") "ডেলিভারি সম্পন্ন হয়েছে?" else "অর্ডার কনফার্ম করবেন?"
        val message = when (status) {
            "delivered" -> "অর্ডার #" + order.id.take(8).uppercase() + " ডেলিভার্ড হিসেবে আপডেট হবে।"
            else -> "অর্ডার #" + order.id.take(8).uppercase() + " কনফার্মড হিসেবে আপডেট হবে।"
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("ফিরে যান", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                viewModel.runTask("স্ট্যাটাস আপডেট হয়েছে", "orders", "products", "suppliers") {
                    viewModel.repo.updateOrderStatus(orderId, status)
                }
            }
            .show()
    }

    private fun showCancellationReasonDialog(order: Order) {
        val input = TextInputEditText(requireContext()).apply { hint = "অর্ডার বাতিলের কারণ লিখুন"; minLines = 2; maxLines = 4 }
        val wrap = TextInputLayout(requireContext()).apply { hint = "Cancellation reason"; boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE; addView(input); setPadding(dp(18), dp(8), dp(18), dp(4)) }
        val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle("অর্ডার বাতিলের কারণ")
            .setMessage("কারণটি অর্ডারের অভ্যন্তরীণ অ্যাডমিন নোটে সংরক্ষণ হবে।").setView(wrap)
            .setNegativeButton("ফিরে যান", null).setPositiveButton("বাতিল নিশ্চিত করুন", null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val reason = input.text?.toString()?.trim().orEmpty()
            if (reason.isBlank()) wrap.error = "বাতিলের কারণ লিখুন" else {
                dialog.dismiss()
                viewModel.runTask("অর্ডার বাতিল হয়েছে", "orders", "products", "suppliers") {
                    val note = listOf(order.admin_note, "বাতিলের কারণ: $reason").filter { it.isNotBlank() }.joinToString("\n")
                    viewModel.repo.saveOrderNote(order.id, note)
                    viewModel.repo.updateOrderStatus(order.id, "cancelled")
                }
            }
        } }
        dialog.show()
    }

    private fun dialogSection(title: String, body: String, prominent: Boolean = false): View {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(14).toFloat()
            cardElevation = 0f
            strokeWidth = dp(1)
            setStrokeColor(Color.rgb(229, 220, 204))
            setCardBackgroundColor(if (prominent) Color.rgb(244, 239, 228) else Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
        }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(11), dp(13), dp(12))
        }
        box.addView(dialogHeading(title))
        val value = TextView(requireContext()).apply {
            text = body
            textSize = 12f
            setTextColor(Color.rgb(69, 76, 86))
            setLineSpacing(dp(3).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) }
        }
        box.addView(value)
        card.addView(box)
        return card
    }

    private fun dialogHeading(value: String) = TextView(requireContext()).apply {
        text = value
        textSize = 13f
        setTextColor(Color.rgb(24, 43, 65))
        setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun roundedBackground(fill: Int, radius: Int, stroke: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius.toFloat()
            setStroke(dp(1), stroke)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun statusLabel(status: String): String = when (status.lowercase()) {
        "pending" -> "পেন্ডিং"
        "confirmed" -> "কনফার্মড"
        "processing" -> "প্রসেসিং"
        "supplier_ordered" -> "সাপ্লায়ার অর্ডার"
        "shipped" -> "শিপড"
        "delivered" -> "ডেলিভার্ড"
        "cancelled" -> "বাতিল"
        else -> status.uppercase()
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
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("কোন সাপ্লায়ারকে পাঠাবেন?")
                .setItems(names) { _, idx ->
                    AdminUtils.openWhatsApp(requireContext(), ready[idx].first.whatsapp, buildMsg(order, ready[idx].second))
                }.setNegativeButton("বাতিল", null)
                .show()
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
    private val onImageClick: (String) -> Unit,
    private val onSelectionChanged: (Set<String>) -> Unit
) : ListAdapter<Order, OrderAdapter.VH>(Diff) {

    private val selectedIds = linkedSetOf<String>()
    fun setSelectedIds(ids: Set<String>) { selectedIds.clear(); selectedIds.addAll(ids); notifyDataSetChanged() }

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
            tvItemsSummary.text = o.items.joinToString("\n") { "• ${it.title} ×${it.qty} · ৳${it.price.toInt()}" }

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
