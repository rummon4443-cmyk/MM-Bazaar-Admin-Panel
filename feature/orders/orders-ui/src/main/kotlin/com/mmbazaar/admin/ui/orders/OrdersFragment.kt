package com.mmbazaar.admin.ui.orders

import com.mmbazaar.admin.ui.AdminToast
import com.mmbazaar.admin.ui.AdminNavigator
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.content.Intent
import android.content.ClipData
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
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.feature.orders.R as OrdersR
import com.mmbazaar.admin.presentation.R as CoreR
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.data.model.OrderItem
import com.mmbazaar.admin.feature.orders.databinding.FragmentOrdersBinding
import com.mmbazaar.admin.feature.orders.databinding.ItemOrderBinding
import com.mmbazaar.admin.ui.media.ImageViewer
import com.mmbazaar.admin.util.AdminUtils
import coil.load
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import com.mmbazaar.admin.domain.orders.filter.OrderFilterPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat

class OrdersFragment : Fragment(OrdersR.layout.fragment_orders) {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!
    private val ordersViewModel: OrdersViewModel by viewModels()
    private val selectedOrderIds = linkedSetOf<String>()
    private var currentVisibleOrders: List<Order> = emptyList()
    private var pageFilteredOrders: List<Order> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentOrdersBinding.bind(view)

        val pageStatus = MutableStateFlow(arguments?.getString(ARG_STATUS) ?: "all")
        val pageSearch = MutableStateFlow(arguments?.getString(ARG_QUERY).orEmpty())
        var filtersExpanded = false
        binding.btnToggleOrderFilters.setOnClickListener {
            filtersExpanded = !filtersExpanded
            binding.orderAdvancedFilters.visibility = if (filtersExpanded) View.VISIBLE else View.GONE
            binding.btnToggleOrderFilters.text =
                if (filtersExpanded) "ফিল্টার ও বাল্ক অ্যাকশন লুকান" else "ফিল্টার ও বাল্ক অ্যাকশন দেখুন"
        }

        val activeStatus = pageStatus.value
        val statusTitle = when (activeStatus) {
            "pending" -> "পেন্ডিং অর্ডার"
            "confirmed" -> "কনফার্মড অর্ডার"
            "processing" -> "প্রসেসিং অর্ডার"
            "supplier_ordered" -> "সাপ্লায়ার অর্ডার"
            "shipped" -> "শিপড অর্ডার"
            "delivered" -> "ডেলিভার্ড অর্ডার"
            "cancelled" -> "বাতিল অর্ডার"
            else -> "সকল অর্ডার"
        }
        binding.tvOrderPageTitle.text = statusTitle
        binding.orderSummaryStats.visibility = if (activeStatus == "all") View.VISIBLE else View.GONE
        val isDedicatedStatusPage = activeStatus != "all"
        if (isDedicatedStatusPage) {
            binding.tvOrderStatusLabel.visibility = View.GONE
            binding.chipGroupOrderFilter.visibility = View.GONE
        }

        val adapter = OrderAdapter(
            isFraudPhone = { phone -> ordersViewModel.orders.value.count { it.phone == phone && it.status == "cancelled" } >= 2 },
            onDetails = { order ->
                val actions = mutableListOf<Pair<String, () -> Unit>>()
                actions += "অর্ডার বিস্তারিত" to { (activity as? AdminNavigator)?.openOrderDetails(order.id, "order-details") ?: showOrderDetailDialog(order) }
                actions += "বিল / ইনভয়েস" to { AdminUtils.shareInvoiceImage(requireContext(), order, ordersViewModel.settings.value.phone) }
                if (order.status.equals("pending", true)) {
                    actions += "অর্ডার কনফার্ম" to { confirmStatusChange(order.id, "confirmed") }
                }
                if (!order.status.equals("delivered", true) && !order.status.equals("cancelled", true)) {
                    actions += "কুরিয়ার পরিচালনা" to { showCourierDialog(order) }
                    actions += "সাপ্লায়ার পরিচালনা" to { sendToSuppliers(order) }
                    actions += "অর্ডার বাতিল" to { confirmStatusChange(order.id, "cancelled") }
                }
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("অর্ডার #${order.id.take(8).uppercase()} · অ্যাকশন")
                    .setItems(actions.map { it.first }.toTypedArray()) { _, which -> actions[which].second() }
                    .setNegativeButton("বন্ধ", null)
                    .show()
            },
            onStatusChange = { id, status -> confirmStatusChange(id, status) },
            onBillClick = { AdminUtils.shareInvoiceImage(requireContext(), it, ordersViewModel.settings.value.phone) },
            onCourierClick = { showCourierDialog(it) },
            onSupplierWaClick = { sendToSuppliers(it) },
            onImageClick = { imageUrl ->
                ImageViewer(requireContext()).show(imageUrl)
            },
            onSelectionChanged = { ids ->
                selectedOrderIds.clear()
                selectedOrderIds.addAll(ids)
                updateSelectionUi()
            },
            sourceLabel = ordersViewModel::orderSourceLabel,
            supplierStatusLabel = ordersViewModel::supplierStatusLabel
        )

        binding.rvOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOrders.setHasFixedSize(false)
        binding.rvOrders.clipToPadding = false
        val listPadding = dp(3)
        binding.rvOrders.setPadding(listPadding, listPadding, listPadding, listPadding)
        binding.rvOrders.adapter = adapter
        binding.rvOrders.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                refreshVisibleSupplierStates()
            }
        })

        val refreshOrders: () -> Unit = {
            lifecycleScope.launch {
                runCatching { ordersViewModel.refreshOrders().join() }
                    .onFailure { ordersViewModel.showMsg("অর্ডার রিফ্রেশ ব্যর্থ: ${it.message}", true) }
                _binding?.swipeRefreshOrd?.isRefreshing = false
            }
        }
        binding.swipeRefreshOrd.setOnRefreshListener { refreshOrders() }
        binding.btnRefreshOrders.setOnClickListener { binding.swipeRefreshOrd.isRefreshing = true; refreshOrders() }

        binding.etOrderSearch.setText(pageSearch.value)
        binding.etOrderSearch.doAfterTextChanged { pageSearch.value = it?.toString().orEmpty() }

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

        ordersViewModel.refreshOrdersContext()
        viewLifecycleOwner.lifecycleScope.launch {
            ordersViewModel.toastEvent.collect { (message, isError) ->
                AdminToast.show(binding.root, message, isError)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                ordersViewModel.supplierFulfillment.collect { states ->
                    adapter.setSupplierFulfillmentStates(states)
                }
            }
        }

        binding.chipGroupOrderFilter.setOnCheckedStateChangeListener { _, ids ->
            pageStatus.value = when (ids.firstOrNull()) {
                OrdersR.id.chipOrdPending -> "pending"
                OrdersR.id.chipOrdConfirmed -> "confirmed"
                OrdersR.id.chipOrdProcessing -> "processing"
                OrdersR.id.chipOrdSupOrdered -> "supplier_ordered"
                OrdersR.id.chipOrdShipped -> "shipped"
                OrdersR.id.chipOrdDelivered -> "delivered"
                OrdersR.id.chipOrdCancelled -> "cancelled"
                else -> "all"
            }
        }

        val selectedStatusChip = when (pageStatus.value) {
            "pending" -> OrdersR.id.chipOrdPending
            "confirmed" -> OrdersR.id.chipOrdConfirmed
            "processing" -> OrdersR.id.chipOrdProcessing
            "supplier_ordered" -> OrdersR.id.chipOrdSupOrdered
            "shipped" -> OrdersR.id.chipOrdShipped
            "delivered" -> OrdersR.id.chipOrdDelivered
            "cancelled" -> OrdersR.id.chipOrdCancelled
            else -> OrdersR.id.chipOrdAll
        }
        binding.chipGroupOrderFilter.check(selectedStatusChip)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    ordersViewModel.orders,
                    pageSearch.debounce(200),
                    pageStatus
                ) { allOrders, query, status ->
                    OrderFilterPolicy.filterOrders(allOrders, query, status)
                }.collect { orders ->
                    pageFilteredOrders = orders
                    val allOrders = ordersViewModel.orders.value
                    updateStatusChipCounts(allOrders)
                    binding.tvOrdersTotalStat.text = allOrders.size.toString()
                    binding.tvOrdersPendingStat.text = allOrders.count { it.status.equals("pending", true) }.toString()
                    val salesTotal = allOrders.filter { it.status.equals("delivered", ignoreCase = true) }.sumOf { it.total_amount.coerceAtLeast(0.0) }
                    binding.tvOrdersSalesStat.text = "৳${salesTotal.toInt()}"
                    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    binding.tvOrdersTodayStat.text = "আজ: ${allOrders.count { it.created_at.startsWith(todayKey) }} অর্ডার"
                    selectedOrderIds.retainAll(ordersViewModel.orders.value.map { it.id }.toSet())
                    renderVisibleOrders(orders)
                    binding.rvOrders.post { refreshVisibleSupplierStates() }
                    adapter.setSelectedIds(selectedOrderIds)
                    updateSelectionUi()
                }
            }
        }
    }

    private fun updateStatusChipCounts(allOrders: List<Order>) {
        val counts = allOrders.groupingBy { it.status.trim().lowercase(Locale.ROOT) }.eachCount()
        binding.chipOrdAll.text = "সকল অর্ডার (${allOrders.size})"
        binding.chipOrdPending.text = "করণীয় · পেন্ডিং (${counts["pending"] ?: 0})"
        binding.chipOrdConfirmed.text = "কনফার্মড (${counts["confirmed"] ?: 0})"
        binding.chipOrdProcessing.text = "প্রসেসিং (${counts["processing"] ?: 0})"
        binding.chipOrdSupOrdered.text = "সাপ্লায়ার (${counts["supplier_ordered"] ?: 0})"
        binding.chipOrdShipped.text = "শিপড (${counts["shipped"] ?: 0})"
        binding.chipOrdDelivered.text = "সম্পন্ন (${counts["delivered"] ?: 0})"
        binding.chipOrdCancelled.text = "বাতিল (${counts["cancelled"] ?: 0})"
    }

    private fun refreshVisibleSupplierStates() {
        if (_binding == null) return
        val layoutManager = binding.rvOrders.layoutManager as? LinearLayoutManager ?: return
        val first = layoutManager.findFirstVisibleItemPosition()
        val last = layoutManager.findLastVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION || last < first || currentVisibleOrders.isEmpty()) return
        val start = first.coerceIn(0, currentVisibleOrders.lastIndex)
        val endExclusive = (last + 1).coerceIn(start + 1, currentVisibleOrders.size)
        val visibleIds = currentVisibleOrders.subList(start, endExclusive).map { it.id }
        ordersViewModel.refreshSupplierFulfillment(visibleIds)
    }

    private fun renderVisibleOrders(source: List<Order> = pageFilteredOrders) {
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
                                val oldNote = ordersViewModel.orders.value.firstOrNull { it.id == id }?.admin_note.orEmpty()
                                val newNote = listOf(oldNote, "বাতিলের কারণ: $reason").filter { it.isNotBlank() }.joinToString("\n")
                                ordersViewModel.saveOrderNote(id, newNote, refresh = false)
                            }
                            ordersViewModel.updateOrderStatus(id, status, refresh = false)
                            updatedCount++
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            failedIds.add(id.take(8).uppercase())
                        }
                    }
                    ordersViewModel.refreshOrders().join()
                    listOf("products", "suppliers").forEach { table ->
                        runCatching { ordersViewModel.refreshContextTable(table).join() }
                    }
                    if (failedIds.isEmpty()) {
                        ordersViewModel.showMsg("$updatedCount টি অর্ডার সফলভাবে আপডেট হয়েছে")
                    } else {
                        ordersViewModel.showMsg("$updatedCount টি আপডেট হয়েছে, ${failedIds.size} টি ব্যর্থ (#${failedIds.joinToString(", #")})", true)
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
        val createdAtLabel = o.created_at.take(16).replace('T', ' ').ifBlank { "সময় পাওয়া যায়নি" }
        val paymentLabel = when (o.payment_method.lowercase()) {
            "cod", "cash_on_delivery" -> "ক্যাশ অন ডেলিভারি (COD)"
            "bkash" -> "বিকাশ"
            "nagad" -> "নগদ"
            "rocket" -> "রকেট"
            "online" -> "অনলাইন পেমেন্ট"
            else -> o.payment_method.ifBlank { "উল্লেখ নেই" }
        }
        val validPurchaseItems = o.items.filter { it.purchasePrice > 0.0 && it.qty > 0 }
        val missingPurchaseItems = o.items.count { it.purchasePrice <= 0.0 && it.qty > 0 }
        val purchaseTotal = validPurchaseItems.sumOf { it.purchasePrice * it.qty }
        val purchaseTotalLabel = if (missingPurchaseItems == 0) "৳" + purchaseTotal.toInt()
            else "৳" + purchaseTotal.toInt() + " · $missingPurchaseItems টি পণ্যের ক্রয়মূল্য নেই"
        content.addView(dialogSection(
            "অর্ডার #" + shortId,
            "বর্তমান অবস্থা: " + statusLabel(o.status) +
                "\nঅর্ডারের তারিখ ও সময়: " + createdAtLabel +
                "\nপেমেন্ট পদ্ধতি: " + paymentLabel +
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
                " পিস\n   বিক্রয়মূল্য: ৳" + item.price.toInt() + " × " + item.qty +
                " = ৳" + (item.price * item.qty).toInt() +
                "\n   ক্রয়মূল্য: " + if (item.purchasePrice > 0.0)
                    "৳" + item.purchasePrice.toInt() + " × " + item.qty + " = ৳" + (item.purchasePrice * item.qty).toInt()
                else "তথ্য পাওয়া যায়নি"
        }.joinToString("\n\n")
        content.addView(dialogSection("অর্ডারের পণ্য", itemsTxt.ifBlank { "কোনো পণ্য পাওয়া যায়নি" }))
        content.addView(dialogSection(
            "পেমেন্ট ও হিসাব",
            "পেমেন্ট পদ্ধতি: " + paymentLabel +
                "\nট্রানজেকশন আইডি: " + (o.trx_id ?: "প্রযোজ্য নয়") +
                "\nসাবটোটাল: ৳" + o.subtotal.toInt() +
                "\nডেলিভারি চার্জ: ৳" + o.delivery_charge.toInt() +
                "\nসর্বমোট: ৳" + o.total_amount.toInt() +
                "\nসব পণ্যের মোট ক্রয়মূল্য: " + purchaseTotalLabel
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
                ordersViewModel.runTask("অ্যাডমিন নোট সেভ হয়েছে", "orders") {
                    ordersViewModel.saveOrderNote(o.id, etNote.text?.toString().orEmpty().trim())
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
                        ordersViewModel.runTask("অর্ডার ডিলিট হয়েছে", "orders", "products", "suppliers") {
                            ordersViewModel.deleteFullOrder(o)
                        }
                    }
                    .show()
            }
            .show()
    }


    private fun showSupplierFulfillmentDialog(order: Order) {
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = runCatching { ordersViewModel.fetchSupplierFulfillment(order.id) }
                .getOrElse {
                    ordersViewModel.showMsg("সাপ্লায়ার তথ্য লোড হয়নি: ${it.message}", true)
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
                    ordersViewModel.runTask("সাপ্লায়ার fulfillment তথ্য সেভ হয়েছে", "orders") {
                        ordersViewModel.saveSupplierFulfillment(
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
                    ordersViewModel.runTask("কুরিয়ারে বুকিং তথ্য সেভ হয়েছে", "orders") {
                        ordersViewModel.dispatchCourier(order, spinner.selectedItem.toString(), trackingId)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmStatusChange(orderId: String, status: String) {
        val order = ordersViewModel.orders.value.firstOrNull { it.id == orderId } ?: return
        if (status == "cancelled") {
            showCancellationReasonDialog(order)
            return
        }

        val statusLabels = mapOf(
            "confirmed" to "কনফার্মড",
            "processing" to "প্রসেসিং",
            "supplier_ordered" to "সাপ্লায়ার অর্ডার",
            "shipped" to "শিপড",
            "delivered" to "ডেলিভার্ড"
        )
        val targetLabel = statusLabels[status] ?: run {
            ordersViewModel.showMsg("অজানা অর্ডার স্ট্যাটাস: $status", true)
            return
        }
        val shortId = order.id.take(8).uppercase()
        val title = when (status) {
            "delivered" -> "ডেলিভারি সম্পন্ন হয়েছে?"
            "shipped" -> "অর্ডার কুরিয়ারে পাঠানো হয়েছে?"
            "supplier_ordered" -> "সাপ্লায়ার অর্ডার করা হয়েছে?"
            "processing" -> "অর্ডার প্রসেসিং শুরু করবেন?"
            else -> "অর্ডার কনফার্ম করবেন?"
        }
        val message = "অর্ডার #$shortId এর স্ট্যাটাস “$targetLabel” হবে।"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("ফিরে যান", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                ordersViewModel.runTask("অর্ডার $targetLabel হিসেবে আপডেট হয়েছে", "orders", "products", "suppliers") {
                    ordersViewModel.updateOrderStatus(orderId, status)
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
                ordersViewModel.runTask("অর্ডার বাতিল হয়েছে", "orders", "products", "suppliers") {
                    val note = listOf(order.admin_note, "বাতিলের কারণ: $reason").filter { it.isNotBlank() }.joinToString("\n")
                    ordersViewModel.saveOrderNote(order.id, note)
                    ordersViewModel.updateOrderStatus(order.id, "cancelled")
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

    companion object {
        private const val ARG_STATUS = "orders_page_status"
        private const val ARG_QUERY = "orders_page_query"

        fun newInstance(status: String = "all", query: String = ""): OrdersFragment =
            OrdersFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_STATUS, status)
                    putString(ARG_QUERY, query)
                }
            }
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
        val suppliers = ordersViewModel.suppliers.value.associateBy { it.id }
        val products = ordersViewModel.products.value.associateBy { it.id }
        val grouped = order.items.groupBy { item ->
            item.supplierId?.takeIf { it.isNotBlank() }
                ?: products[item.id]?.supplier_id?.takeIf { !it.isNullOrBlank() && it != "own" }
        }
        val ready = grouped.mapNotNull { (supplierId, items) ->
            val supplier = supplierId?.let { suppliers[it] }
            if (supplier != null && supplier.whatsapp.isNotBlank()) Triple(supplier, items, products) else null
        }
        if (ready.isEmpty()) {
            ordersViewModel.showMsg("এই অর্ডারের পণ্যের জন্য বৈধ সাপ্লায়ার বা WhatsApp নম্বর পাওয়া যায়নি", true)
            return
        }
        val unmatchedCount = grouped.filterKeys { it == null || suppliers[it]?.whatsapp.isNullOrBlank() }.values.sumOf { it.size }
        if (unmatchedCount > 0) {
            ordersViewModel.showMsg("$unmatchedCount টি পণ্যের সাপ্লায়ার/WhatsApp নম্বর পাওয়া যায়নি; শুধু শনাক্ত হওয়া পণ্য পাঠানো হবে", true)
        }
        if (ready.size == 1) {
            val (supplier, items, productMap) = ready.first()
            shareSupplierOrder(order, supplier, items, productMap)
        } else {
            val labels = ready.map { (supplier, items) -> "${supplier.name} (${items.size} টি পণ্য)" }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("কোন সাপ্লায়ারকে পাঠাবেন?")
                .setItems(labels) { _, index ->
                    val (supplier, items, productMap) = ready[index]
                    shareSupplierOrder(order, supplier, items, productMap)
                }
                .setNegativeButton("বাতিল", null)
                .show()
        }
    }

    private fun shareSupplierOrder(
        order: Order,
        supplier: com.mmbazaar.admin.data.model.Supplier,
        items: List<OrderItem>,
        products: Map<String, com.mmbazaar.admin.data.model.Product>
    ) {
        val appContext = requireContext()
        viewLifecycleOwner.lifecycleScope.launch {
            val resolvedItems = items.map { item ->
                val product = products[item.id]
                item.copy(
                    purchasePrice = item.purchasePrice.takeIf { it > 0.0 } ?: (product?.purchase_price ?: 0.0),
                    imageUrl = item.imageUrl.ifBlank { product?.image_url.orEmpty() }
                )
            }
            val message = buildMsg(order, supplier.name, supplier.whatsapp, resolvedItems)
            val imageFiles = withContext(Dispatchers.IO) {
                resolvedItems.mapIndexedNotNull { index, item ->
                    val imageUrl = item.imageUrl.trim()
                    if (!imageUrl.startsWith("https://", true) && !imageUrl.startsWith("http://", true)) {
                        null
                    } else {
                        runCatching {
                            val connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 10_000
                                readTimeout = 15_000
                                instanceFollowRedirects = true
                            }
                            try {
                                connection.connect()
                                if (connection.responseCode !in 200..299) throw IllegalStateException("Image HTTP ${connection.responseCode}")
                                val file = File(appContext.cacheDir, "supplier_${order.id.take(8)}_${index + 1}.img")
                                connection.inputStream.use { input ->
                                    file.outputStream().use { output ->
                                        val buffer = ByteArray(8 * 1024)
                                        var total = 0L
                                        while (true) {
                                            val count = input.read(buffer)
                                            if (count < 0) break
                                            total += count
                                            if (total > 12L * 1024L * 1024L) throw IllegalStateException("Image too large")
                                            output.write(buffer, 0, count)
                                        }
                                    }
                                }
                                file.takeIf { it.length() > 0L }
                            } finally {
                                connection.disconnect()
                            }
                        }.getOrNull()
                    }
                }
            }
            if (!isAdded) return@launch
            if (imageFiles.isEmpty()) {
                AdminUtils.openWhatsApp(requireContext(), supplier.whatsapp, message)
                ordersViewModel.showMsg("পণ্যের ছবি ডাউনলোড করা যায়নি; অর্ডারের তথ্য WhatsApp-এ খোলা হয়েছে", true)
                return@launch
            }
            runCatching {
                val uris = ArrayList(imageFiles.map {
                    FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", it)
                })
                val shareIntent = if (uris.size == 1) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, uris.first())
                    }
                } else {
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/*"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    }
                }
                shareIntent.putExtra(Intent.EXTRA_TEXT, message)
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val clip = ClipData.newUri(appContext.contentResolver, "Supplier order images", uris.first())
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                shareIntent.clipData = clip
                startActivity(Intent.createChooser(shareIntent, "WhatsApp-এ সাপ্লায়ার অর্ডার ও ছবি শেয়ার করুন"))
                ordersViewModel.showMsg("${imageFiles.size} টি পণ্যের ছবি সংযুক্ত হয়েছে। শেয়ার তালিকা থেকে WhatsApp বেছে সাপ্লায়ারের চ্যাটে পাঠান।")
            }.onFailure {
                ordersViewModel.showMsg("ছবি শেয়ার করা যায়নি: ${it.message}", true)
            }
        }
    }

    private fun buildMsg(
        order: Order,
        supplierName: String,
        supplierPhone: String,
        items: List<OrderItem>
    ): String {
        val money = DecimalFormat("#,##0.##")
        fun taka(value: Double) = "৳${money.format(value)}"
        val validItems = items.filter { it.qty > 0 }
        val missingPurchasePrice = validItems.count { it.purchasePrice <= 0.0 }
        val purchaseTotal = validItems.filter { it.purchasePrice > 0.0 }
            .sumOf { it.purchasePrice * it.qty }
        val sellingTotal = validItems.sumOf { it.price.coerceAtLeast(0.0) * it.qty }
        val itemDetails = validItems.mapIndexed { index, item ->
            val quantity = item.qty
            val purchaseUnit = item.purchasePrice
            val sellingUnit = item.price.coerceAtLeast(0.0)
            val purchaseLine = purchaseUnit * quantity
            val sellingLine = sellingUnit * quantity
            buildString {
                append("━━━━━━━━━━━━━━━━━━")
                append("\n🛍️ পণ্য ${index + 1}: ${item.title}")
                append("\n📏 সাইজ: ${item.selectedSize.ifBlank { "প্রযোজ্য নয়" }}")
                append("\n🎨 রং: ${item.selectedColor.ifBlank { "প্রযোজ্য নয়" }}")
                append("\n🔢 পরিমাণ: $quantity পিস")
                append("\n\n📥 সাপ্লায়ার ক্রয়মূল্য (প্রতি পিস): ${if (purchaseUnit > 0.0) taka(purchaseUnit) else "তথ্য নেই"}")
                append("\n📥 এই পণ্যের মোট ক্রয়মূল্য: ${if (purchaseUnit > 0.0) taka(purchaseLine) else "হিসাব করা যায়নি"}")
                append("\n🏷️ কাস্টমার বিক্রয়মূল্য (প্রতি পিস): ${taka(sellingUnit)}")
                append("\n🏷️ কাস্টমারের মোট বিক্রয়মূল্য: ${taka(sellingLine)}")
                if (item.imageUrl.isNotBlank()) append("\n🖼️ ছবির লিংক: ${item.imageUrl}")
            }
        }.joinToString("\n\n")
        return buildString {
            append("📦 *MM BAZAAR | সাপ্লায়ার অর্ডার*")
            append("\n🧾 অর্ডার নম্বর: #${order.id.take(8).uppercase()}")
            append("\n🏪 সাপ্লায়ার: $supplierName")
            append("\n📞 WhatsApp: $supplierPhone")
            append("\n\n👤 *কাস্টমারের তথ্য*")
            append("\nনাম: ${order.customer_name.ifBlank { "নাম দেওয়া হয়নি" }}")
            append("\nমোবাইল: ${order.phone.ifBlank { "নম্বর দেওয়া হয়নি" }}")
            append("\nডেলিভারি ঠিকানা: ${order.address.ifBlank { "ঠিকানা দেওয়া হয়নি" }}")
            if (order.notes.isNotBlank()) append("\nকাস্টমারের নির্দেশনা: ${order.notes}")
            append("\n\n📋 *পণ্যের বিবরণ ও মূল্য*")
            append("\n$itemDetails")
            append("\n\n━━━━━━━━━━━━━━━━━━")
            append("\n📦 মোট পরিমাণ: ${validItems.sumOf { it.qty }} পিস")
            append("\n📥 *সর্বমোট সাপ্লায়ার ক্রয়মূল্য: ${if (missingPurchasePrice == 0) taka(purchaseTotal) else taka(purchaseTotal) + " ( $missingPurchasePrice টি পণ্যের ক্রয়মূল্য অনুপস্থিত )"}*")
            append("\n🏷️ *কাস্টমারের পণ্য বিক্রয়মূল্য: ${taka(sellingTotal)}*")
            append("\n🚚 কাস্টমারের ডেলিভারি চার্জ: ${taka(order.delivery_charge)}")
            append("\n💳 কাস্টমারের অর্ডার সর্বমোট: ${taka(order.total_amount)}")
            append("\n\nℹ️ নোট: ক্রয়মূল্য সাপ্লায়ারের হিসাবের জন্য এবং বিক্রয়মূল্য MM BAZAAR-এর কাস্টমার অর্ডারের রেফারেন্স হিসেবে দেওয়া হলো।")
            append("\n\nধন্যবাদ,")
            append("\n*MM BAZAAR টিম*")
        }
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
