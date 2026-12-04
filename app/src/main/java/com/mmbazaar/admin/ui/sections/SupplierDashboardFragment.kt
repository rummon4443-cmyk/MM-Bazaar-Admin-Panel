package com.mmbazaar.admin.ui.sections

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
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.ResellhatSyncRun
import com.mmbazaar.admin.data.model.Supplier
import com.mmbazaar.admin.ui.AdminViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SupplierDashboardFragment : Fragment() {
    private val viewModel: AdminViewModel by activityViewModels()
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
        addText("Resellhat", 26f, Color.rgb(18, 35, 65), true)
        addText("SUPPLIER CONTROL CENTER  •  LIVE REPORT", 11f, Color.rgb(92, 111, 139), true)
        statusText = addCard("সংযোগের অবস্থা", "ডেটা লোড হচ্ছে…")
        supplierText = addCard("Supplier Configuration", "API সংযোগ যাচাই হচ্ছে…")
        syncButton = MaterialButton(requireContext()).apply {
            text = "⟳  ১০টি পণ্যের Pilot Sync"
            isAllCaps = false
            cornerRadius = dp(14)
            setBackgroundColor(Color.rgb(19, 48, 91))
            setTextColor(Color.WHITE)
            setOnClickListener { startSync() }
        }
        content.addView(syncButton, matchWidth(dp(52)).apply { topMargin = dp(12); bottomMargin = dp(14) })
        addText("SYNC PERFORMANCE", 12f, Color.rgb(92, 111, 139), true)
        chart = BarChart(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(210))
            setNoDataText("প্রথম Sync-এর পর চার্ট দেখা যাবে")
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setFitBars(true)
            description = Description().apply { isEnabled = false }
            axisRight.isEnabled = false
            axisLeft.axisMinimum = 0f
            axisLeft.textColor = Color.DKGRAY
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.valueFormatter = IndexAxisValueFormatter(listOf("নতুন", "আপডেট", "বাদ", "ব্যর্থ"))
            legend.isEnabled = false
        }
        addCardView(chart)
        metricsText = addCard("PRODUCT OVERVIEW", "পণ্যের তথ্য লোড হচ্ছে…")
        ordersText = addCard("পুরোনো Resellhat অর্ডার", "অর্ডার রিপোর্ট লোড হচ্ছে…")
        addText("LATEST SYNC", 12f, Color.rgb(92, 111, 139), true)
        historyText = addCard("Sync History", "এখনো কোনো Sync হয়নি")
        addText("LIVE ACTIVITY", 12f, Color.rgb(92, 111, 139), true)
        eventsText = addCard("Sync Events", "রিপোর্ট অপেক্ষমাণ…")
        addText("রিপোর্ট Supabase Realtime থেকে আপডেট হবে। API Key এবং Endpoint নিরাপত্তার জন্য এখানে দেখানো হয় না।", 11f, Color.GRAY, false)
    }

    private fun renderSupplier(s: Supplier) {
        supplierText.text = "লাভের হার  ${s.profit_percent}%\nডেলিভারি খরচ  ৳${s.delivery_cost.toInt()}\nমোট বিল  ৳${s.total_bill.toInt()}\nপরিশোধ  ৳${s.total_paid.toInt()}\nবকেয়া  ৳${s.dueAmount.toInt()}\nনতুন পণ্যের Default Stock  50\nAPI Endpoint  ${if (s.api_endpoint.isNotBlank()) "Configured" else "Missing"}\nAPI Key  ${if (s.api_key.isNotBlank()) "Configured • Hidden" else "Missing"}"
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

    private fun startSync() {
        syncButton.isEnabled = false
        syncButton.text = "Sync চলছে…"
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { viewModel.repo.triggerResellhatSync("pilot") }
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
                syncButton.text = "⟳  ১০টি পণ্যের Pilot Sync"
            }
        }
    }

    private fun addCard(title: String, body: String): TextView {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(232, 237, 245)
            strokeWidth = dp(1)
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
            }
            box.addView(TextView(context).apply {
                text = title
                textSize = 12f
                setTextColor(Color.rgb(102, 117, 139))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            val value = TextView(context).apply {
                text = body
                textSize = 14f
                setTextColor(Color.rgb(31, 47, 70))
                setPadding(0, dp(8), 0, 0)
                setLineSpacing(dp(3).toFloat(), 1f)
            }
            box.addView(value)
            addView(box)
            tag = value
        }
        content.addView(card, matchWidth(dp(10)))
        return card.tag as TextView
    }

    private fun addCardView(view: View) {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(Color.WHITE)
            strokeColor = Color.rgb(232, 237, 245)
            strokeWidth = dp(1)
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
