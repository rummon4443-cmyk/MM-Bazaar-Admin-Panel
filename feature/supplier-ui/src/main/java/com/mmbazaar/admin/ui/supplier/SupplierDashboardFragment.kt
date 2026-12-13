package com.mmbazaar.admin.ui.supplier

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.data.supplier.SupplierBalancePolicy
import com.mmbazaar.admin.ui.AdminViewModel
import kotlinx.serialization.json.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SupplierDashboardFragment : Fragment() {
    private val viewModel: AdminViewModel by activityViewModels()
    private val supplierViewModel: SupplierViewModel by viewModels()
    private var supplierId: String = ""
    private lateinit var content: LinearLayout
    private lateinit var chart: BarChart
    private lateinit var statusText: TextView
    private lateinit var metricsText: TextView
    private lateinit var eventsText: TextView
    private lateinit var historyText: TextView
    private lateinit var supplierText: TextView
    private lateinit var ordersText: TextView
    private lateinit var syncButton: MaterialButton
    private lateinit var imageBackfillButton: MaterialButton
    private lateinit var refreshButton: MaterialButton

    companion object {
        fun newInstance(supplierId: String) = SupplierDashboardFragment().apply {
            arguments = Bundle().apply { putString("supplier_id", supplierId) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supplierId = arguments?.getString("supplier_id").orEmpty()
    }

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val scroll = ScrollView(requireContext()).apply { setBackgroundColor(Color.rgb(246, 248, 252)); clipToPadding = false }
        content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(28))
        }
        scroll.addView(content)
        buildUi()
        return scroll
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Dashboard data is remote and may be unavailable (for example, a reporting
        // table permission or network error). Never let an uncaught fetch exception
        // terminate the Android process while this screen is opening.
        viewLifecycleOwner.lifecycleScope.launch {
            listOf("suppliers", "products", "orders", "resellhat_sync_runs").forEach { table ->
                runCatching { viewModel.refreshTable(table) }
                    .onFailure { error ->
                        viewModel.showMsg(
                            if (table.startsWith("resellhat_sync")) "Sync রিপোর্ট লোড হয়নি: ${error.message}"
                            else "ড্যাশবোর্ড ডেটা লোড হয়নি: ${error.message}",
                            true
                        )
                    }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.suppliers.collect { suppliers ->
                        val supplier = suppliers.firstOrNull { it.id == supplierId }
                        if (supplier != null) renderSupplier(supplier)
                    }
                }
                launch {
                    viewModel.products.collect { products ->
                        val supplierProducts = products.filter { it.supplier_id == supplierId }
                        val active = supplierProducts.count { it.is_active }
                        val inactive = supplierProducts.size - active
                        val outOfStock = supplierProducts.count { it.stock <= 0 }
                        metricsText.text = "মোট পণ্য  ${supplierProducts.size}\nসক্রিয়  $active     নিষ্ক্রিয়  $inactive\nস্টক শূন্য  $outOfStock"
                    }
                }
                launch {
                    viewModel.orders.collect { orders ->
                        val related = orders.filter { order -> order.items.any { it.supplierId == supplierId } }
                        val itemCount = related.sumOf { order -> order.items.filter { it.supplierId == supplierId }.sumOf { it.qty } }
                        val itemSales = related.sumOf { order -> order.items.filter { it.supplierId == supplierId }.sumOf { it.price * it.qty } }
                        ordersText.text = "পুরোনো অর্ডার  ${related.size}\nপণ্যের ইউনিট  $itemCount\nঅর্ডার আইটেম বিক্রয়  ৳${itemSales.toInt()}"
                    }
                }
                launch {
                    viewModel.resellhatSyncRuns.collect { runs -> renderRuns(runs) }
                }
                launch {
                    viewModel.resellhatSyncEvents.collect { events ->
                        eventsText.text = if (events.isEmpty()) "এখনো কোনো Sync event নেই" else events.take(12).joinToString("\n\n") {
                            val icon = when (it.level) { "error" -> "✕"; "warning" -> "⚠"; "success" -> "✓"; else -> "•" }
                            "$icon ${it.product_title ?: it.event_type}\n${it.message}  •  ${it.created_at.take(16).replace("T", " ")}"
                        }
                    }
                }
            }
        }
    }

    private fun buildUi() {
        val toolbar = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val backButton = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "‹  সাপ্লায়ার তালিকা"
            isAllCaps = false
            textSize = 11f
            cornerRadius = dp(12)
            minHeight = dp(44)
            setTextColor(Color.rgb(35, 55, 80))
            strokeColor = android.content.res.ColorStateList.valueOf(Color.rgb(215, 224, 235))
            setOnClickListener { parentFragmentManager.popBackStack() }
        }
        refreshButton = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "↻  রিফ্রেশ"
            isAllCaps = false
            textSize = 11f
            cornerRadius = dp(12)
            minHeight = dp(44)
            setTextColor(Color.rgb(23, 107, 80))
            strokeColor = android.content.res.ColorStateList.valueOf(Color.rgb(190, 220, 203))
            setOnClickListener { refreshDashboard() }
        }
        toolbar.addView(backButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8)
        })
        toolbar.addView(refreshButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.72f))
        content.addView(toolbar, matchWidth(dp(12)))
        addHeroHeader()
        addSectionLabel("সংযোগ ও সাপ্লায়ার")
        statusText = addCard("লাইভ সংযোগের অবস্থা", "ডেটা লোড হচ্ছে…")
        supplierText = addCard("সাপ্লায়ার কনফিগারেশন", "API সংযোগ যাচাই হচ্ছে…")

        syncButton = MaterialButton(requireContext()).apply {
            text = "⟳   সব পণ্যের Full Sync"
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(16)
            setBackgroundColor(Color.rgb(23, 107, 80))
            setTextColor(Color.WHITE)
            elevation = dp(3).toFloat()
            minHeight = dp(54)
            setOnClickListener { confirmFullSync() }
        }
        content.addView(syncButton, matchWidth(dp(10)).apply { topMargin = dp(8) })

        imageBackfillButton = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "▣   পুরোনো পণ্যের ছবি স্থানান্তর"
            isAllCaps = false
            textSize = 13f
            cornerRadius = dp(16)
            minHeight = dp(52)
            setTextColor(Color.rgb(35, 75, 120))
            strokeColor = android.content.res.ColorStateList.valueOf(Color.rgb(190, 210, 232))
            setOnClickListener { confirmImageBackfill() }
        }
        content.addView(imageBackfillButton, matchWidth(dp(22)))

        addSectionLabel("Sync পারফরম্যান্স")
        chart = BarChart(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            setNoDataText("প্রথম Sync সম্পন্ন হলে এখানে রিপোর্ট দেখা যাবে")
            setNoDataTextColor(Color.rgb(100, 116, 139))
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setFitBars(true)
            setExtraOffsets(12f, 12f, 12f, 10f)
            description = Description().apply { isEnabled = false }
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            axisLeft.textColor = Color.rgb(100, 116, 139)
            axisLeft.textSize = 10f
            axisLeft.setDrawAxisLine(false)
            axisLeft.gridColor = Color.rgb(235, 239, 245)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.textColor = Color.rgb(71, 85, 105)
            xAxis.textSize = 10f
            xAxis.setDrawGridLines(false)
            xAxis.valueFormatter = IndexAxisValueFormatter(listOf("নতুন", "আপডেট", "বাদ", "ব্যর্থ"))
            legend.isEnabled = false
            animateY(450)
        }
        addCardView(chart)
        addSectionLabel("পণ্যের সারসংক্ষেপ")
        metricsText = addCard("PRODUCT OVERVIEW", "পণ্যের তথ্য লোড হচ্ছে…")
        addSectionLabel("অর্ডার সারসংক্ষেপ")
        ordersText = addCard("Resellhat অর্ডার", "অর্ডার রিপোর্ট লোড হচ্ছে…")
        addSectionLabel("সর্বশেষ Sync")
        historyText = addCard("Sync History", "এখনো কোনো Sync হয়নি")
        addSectionLabel("লাইভ অ্যাক্টিভিটি")
        eventsText = addCard("Sync Events", "রিপোর্ট অপেক্ষমাণ…")
        addFooterNote("রিপোর্ট Supabase থেকে আপডেট হয়। নিরাপত্তার জন্য API Key ও Endpoint গোপন রাখা হয়েছে।")
    }

    private fun addHeroHeader() {
        val hero = MaterialCardView(requireContext()).apply {
            radius = dp(24).toFloat()
            cardElevation = dp(5).toFloat()
            strokeWidth = 0
            setCardBackgroundColor(Color.rgb(19, 48, 78))
        }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
        }
        box.addView(TextView(requireContext()).apply {
            text = "SUPPLIER CONTROL CENTER"
            textSize = 10f
            letterSpacing = 1.2f
            setTextColor(Color.rgb(211, 180, 112))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        box.addView(TextView(requireContext()).apply {
            text = "Resell Hat"
            textSize = 27f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(7), 0, dp(3))
        })
        box.addView(TextView(requireContext()).apply {
            text = "লাইভ সাপ্লায়ার রিপোর্ট ও পণ্য Sync"
            textSize = 13f
            setTextColor(Color.rgb(218, 228, 239))
        })
        hero.addView(box)
        content.addView(hero, matchWidth(dp(18)))
    }

    private fun addSectionLabel(value: String) {
        content.addView(TextView(requireContext()).apply {
            text = value
            textSize = 15f
            setTextColor(Color.rgb(25, 43, 68))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(2), dp(8), dp(2), dp(8))
        }, matchWidth(dp(4)))
    }

    private fun addFooterNote(value: String) {
        content.addView(TextView(requireContext()).apply {
            text = value
            textSize = 11f
            setTextColor(Color.rgb(112, 125, 144))
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(dp(4), dp(12), dp(4), dp(8))
        })
    }

    private fun renderSupplier(s: Supplier) {
        supplierText.text = "লাভের হার  ${s.profit_percent}%\nমোট বিল  ৳${s.total_bill.toInt()}\nপরিশোধ  ৳${s.total_paid.toInt()}\nবকেয়া  ৳${SupplierBalancePolicy.dueAmount(s.total_bill, s.total_paid).toInt()}\nনতুন পণ্যের Default Stock  50\nAPI Endpoint  ${if (s.api_endpoint.isNotBlank()) "Configured" else "Missing"}\nAPI Key  ${if (s.api_key.isNotBlank()) "Configured • Hidden" else "Missing"}"
        statusText.text = if (s.api_endpoint.isNotBlank() && s.api_key.isNotBlank())
            "● API configuration ready\nLive database reporting enabled"
        else "● API configuration incomplete\nSupplier edit থেকে API সেটিংস যাচাই করুন"
    }

    private fun renderRuns(runs: List<ResellhatSyncRun>) {
        val latest = runs.firstOrNull()
        if (latest == null) {
            historyText.text = "এখনো কোনো Sync হয়নি"
            chart.clear()
            chart.invalidate()
            return
        }
        val state = when (latest.status) {
            "running", "queued" -> "চলছে"
            "success" -> "সফল"
            "partial" -> "আংশিক সফল"
            else -> "ব্যর্থ"
        }
        statusText.text = "● ${if (latest.status == "success") "শেষ Sync সফল" else "সর্বশেষ Sync: $state"}\n${latest.message}"
        historyText.text = runs.take(10).joinToString("\n\n") {
            val label = when (it.status) { "success" -> "সফল"; "partial" -> "আংশিক"; "running" -> "চলছে"; "queued" -> "অপেক্ষমাণ"; else -> "ব্যর্থ" }
            "$label  •  ${it.started_at.take(16).replace("T", " ")}\nAPI ${it.total_api}  |  +${it.added}  |  আপডেট ${it.updated}  |  বাদ ${it.skipped}  |  ব্যর্থ ${it.failed}"
        }
        chart.data = BarData(BarDataSet(listOf(
            BarEntry(0f, latest.added.toFloat()),
            BarEntry(1f, latest.updated.toFloat()),
            BarEntry(2f, latest.skipped.toFloat()),
            BarEntry(3f, latest.failed.toFloat())
        ), "Sync").apply {
            colors = listOf(Color.rgb(24, 155, 104), Color.rgb(46, 115, 210), Color.rgb(238, 166, 48), Color.rgb(205, 65, 65))
            valueTextSize = 10f
        }).apply { barWidth = 0.55f }
        chart.invalidate()
        val currentId = viewModel.selectedResellhatRunId.value
        if (currentId != latest.id) {
            viewModel.selectedResellhatRunId.value = latest.id
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { viewModel.refreshTable("resellhat_sync_events") }
                    .onFailure { viewModel.showMsg("Sync event লোড হয়নি: ${it.message}", true) }
            }
        }
    }

    private fun refreshDashboard() {
        refreshButton.isEnabled = false
        refreshButton.text = "লোড হচ্ছে…"
        viewLifecycleOwner.lifecycleScope.launch {
            listOf("suppliers", "products", "orders", "resellhat_sync_runs", "resellhat_sync_events").forEach { table ->
                runCatching { viewModel.refreshTable(table) }
                    .onFailure { error ->
                        viewModel.showMsg("ড্যাশবোর্ড রিফ্রেশ হয়নি: ${error.message}", true)
                    }
            }
            if (isAdded) {
                refreshButton.isEnabled = true
                refreshButton.text = "↻  রিফ্রেশ"
            }
        }
    }

    private fun confirmFullSync() {
        AlertDialog.Builder(requireContext())
            .setTitle("Full Sync শুরু করবেন?")
            .setMessage("সাপ্লায়ারের পণ্য ও সংশ্লিষ্ট তথ্য আবার Sync হবে। চলমান Sync শেষ না হওয়া পর্যন্ত অ্যাপ খোলা রাখুন।")
            .setNegativeButton("এখন নয়", null)
            .setPositiveButton("Full Sync শুরু করুন") { _, _ -> startSync() }
            .show()
    }

    private fun startSync() {
        syncButton.isEnabled = false
        syncButton.text = "Sync চলছে…"
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { supplierViewModel.triggerSync() }
                .onSuccess {
                    viewModel.showMsg("Resellhat Sync সম্পন্ন", false)
                    runCatching { viewModel.refreshTable("resellhat_sync_runs") }
                        .onFailure { viewModel.showMsg("Sync রিপোর্ট রিফ্রেশ হয়নি: ${it.message}", true) }
                    runCatching { viewModel.refreshTable("products") }
                        .onFailure { viewModel.showMsg("পণ্য তালিকা রিফ্রেশ হয়নি: ${it.message}", true) }
                }
                .onFailure {
                    viewModel.showMsg("Sync ব্যর্থ: ${it.message}", true)
                    runCatching { viewModel.refreshTable("resellhat_sync_runs") }
                        .onFailure { viewModel.showMsg("Sync রিপোর্ট রিফ্রেশ হয়নি: ${it.message}", true) }
                }
            if (isAdded) {
                syncButton.isEnabled = true
                syncButton.text = "⟳  সব পণ্যের Full Sync"
            }
        }
    }

    private fun confirmImageBackfill() {
        AlertDialog.Builder(requireContext())
            .setTitle("পুরোনো পণ্যের ছবি স্থানান্তর করবেন?")
            .setMessage("Supabase-এ থাকা ResellHat পণ্যগুলোর পুরোনো supplier-hosted ছবি MM Bazaar Storage-এ কপি হবে। কপি সফল হলেই শুধু image_url বদলাবে। দাম, স্টক, ভ্যারিয়েন্ট, অর্ডার বা পণ্যের অন্য তথ্য পরিবর্তন হবে না।")
            .setNegativeButton("এখন নয়", null)
            .setPositiveButton("স্থানান্তর শুরু করুন") { _, _ -> startImageBackfill() }
            .show()
    }

    private fun startImageBackfill() {
        imageBackfillButton.isEnabled = false
        imageBackfillButton.text = "ছবি স্থানান্তর শুরু হচ্ছে…"
        viewLifecycleOwner.lifecycleScope.launch {
            var cursor: String? = null
            var migrated = 0
            var failed = 0
            var skipped = 0
            var pages = 0
            var done = false
            try {
                while (!done) {
                    val result = supplierViewModel.backfillImages(cursor, 20)
                    pages++
                    migrated += result["migrated"]?.jsonPrimitive?.intOrNull ?: 0
                    failed += result["failed"]?.jsonPrimitive?.intOrNull ?: 0
                    skipped += result["skipped"]?.jsonPrimitive?.intOrNull ?: 0
                    val next = result["next_cursor"]?.jsonPrimitive?.contentOrNull
                    done = result["done"]?.jsonPrimitive?.booleanOrNull ?: false
                    if (!done && (next.isNullOrBlank() || next == cursor)) {
                        throw IllegalStateException("Backfill cursor এগোয়নি; নিরাপত্তার জন্য কাজ থামানো হয়েছে")
                    }
                    cursor = next
                    imageBackfillButton.text = "স্থানান্তর চলছে… $migrated টি সফল"
                }
                viewModel.showMsg("পুরোনো ছবির কাজ শেষ। সফল $migrated, ব্যর্থ $failed, বাদ $skipped।", failed > 0)
                runCatching { viewModel.refreshTable("products") }
                    .onFailure { viewModel.showMsg("পণ্যের তালিকা রিফ্রেশ হয়নি: ${it.message}", true) }
            } catch (error: Exception) {
                viewModel.showMsg("ছবি স্থানান্তর থেমেছে। সফল $migrated, ব্যর্থ $failed, বাদ $skipped। কারণ: ${error.message}", true)
            } finally {
                if (isAdded) {
                    imageBackfillButton.isEnabled = true
                    imageBackfillButton.text = "▣   পুরোনো পণ্যের ছবি স্থানান্তর"
                }
            }
        }
    }

    private fun addCard(title: String, body: String): TextView {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(231, 236, 243)
            strokeWidth = dp(1)
        }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(15), dp(17), dp(16))
        }
        box.addView(TextView(requireContext()).apply {
            text = title.uppercase(Locale.getDefault())
            textSize = 10f
            letterSpacing = 0.7f
            setTextColor(Color.rgb(111, 126, 147))
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        val value = TextView(requireContext()).apply {
            text = body
            textSize = 14f
            setTextColor(Color.rgb(31, 47, 70))
            setPadding(0, dp(9), 0, 0)
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        box.addView(value)
        card.addView(box)
        content.addView(card, matchWidth(dp(10)))
        return value
    }

    private fun addCardView(view: View) {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(18).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(231, 236, 243)
            strokeWidth = dp(1)
            setContentPadding(dp(8), dp(8), dp(8), dp(5))
            addView(view)
        }
        content.addView(card, matchWidth(dp(12)))
    }

    private fun addText(value: String, size: Float, color: Int, bold: Boolean) {
        content.addView(TextView(requireContext()).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(dp(2), dp(8), dp(2), dp(8))
        })
    }

    private fun matchWidth(bottom: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = bottom }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
