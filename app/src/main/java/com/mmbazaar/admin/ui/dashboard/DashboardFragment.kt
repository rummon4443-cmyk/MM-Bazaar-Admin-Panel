package com.mmbazaar.admin.ui.dashboard

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.Expense
import com.mmbazaar.admin.data.model.Order
import com.mmbazaar.admin.databinding.FragmentDashboardBinding
import com.mmbazaar.admin.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.MainActivity
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment
import com.mmbazaar.admin.ui.HeaderWaveDrawable
import kotlinx.coroutines.launch

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDashboardBinding.bind(view)
        binding.headerCard.background = HeaderWaveDrawable(borderWidth = 1.5f * resources.displayMetrics.density)

        binding.swipeRefreshDash.setOnRefreshListener { viewModel.refreshAll() }

        // Header action buttons
        binding.btnHeaderTheme.setOnClickListener { (activity as? MainActivity)?.toggleTheme() }
        binding.btnHeaderMessages.setOnClickListener { (activity as? MainActivity)?.openMessages() }
        binding.btnHeaderLogout.setOnClickListener { (activity as? MainActivity)?.doLogout() }

        // Search
        binding.etDashSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = v.text.toString().trim()
                if (q.isNotEmpty()) {
                    val lower = q.lowercase()
                    val matchedOrder = viewModel.orders.value.any {
                        it.id.lowercase().contains(lower) ||
                            it.phone.contains(q) ||
                            it.customer_name.lowercase().contains(lower)
                    }
                    if (matchedOrder) {
                        viewModel.orderSearchQuery.value = q
                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, OrdersFragment())
                            .addToBackStack(null)
                            .commit()
                    } else {
                        viewModel.productSearchQuery.value = q
                        parentFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, ProductsFragment.newInstance(false))
                            .addToBackStack(null)
                            .commit()
                    }
                }
                true
            } else false
        }

        // Add expense
        binding.btnAddExpense.setOnClickListener {
            val title = binding.etExpTitle.text?.toString()?.trim().orEmpty()
            val amount = binding.etExpAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
            if (title.isEmpty() || amount <= 0) {
                viewModel.showMsg("সঠিক বিবরণ ও টাকা দিন", true)
                return@setOnClickListener
            }
            viewModel.runTask("খরচ যোগ হয়েছে", "expenses") { viewModel.repo.addExpense(title, amount) }
            binding.etExpTitle.text?.clear()
            binding.etExpAmount.text?.clear()
        }

        // Expenses list
        val expAdapter = ExpenseAdapter { exp ->
            viewModel.runTask("খরচ ডিলিট হয়েছে", "expenses") { viewModel.repo.deleteExpense(exp.id) }
        }
        binding.rvExpenses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvExpenses.adapter = expAdapter

        // Collect flows
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.isRefreshing.collect { binding.swipeRefreshDash.isRefreshing = it } }
                launch { viewModel.adminName.collect { binding.tvWelcomeAdmin.text = "স্বাগতম, $it!" } }
                launch {
                    viewModel.dashboardStats.collect { s ->
                        binding.tvStatSales.text = "৳${s.totalSales.toInt()}"
                        binding.tvStatOrders.text = s.totalOrders.toString()
                        binding.tvStatProfit.text = "৳${s.netProfit.toInt()}"
                        binding.tvStatPending.text = s.pendingOrders.toString()
                        binding.tvStatExpense.text = "৳${s.totalExpenses.toInt()}"
                        binding.tvStatSupDue.text = "৳${s.supplierDue.toInt()}"
                        binding.tvStatUsers.text = s.totalCustomers.toString()
                        binding.tvStatBlocked.text = s.blockedCustomers.toString()
                        binding.tvOtherCostTotal.text = "৳${s.otherExpensesTotal.toInt()}"
                        updateLiveReport(s.todayOrders, s.todaySales)
                    }
                }
                launch { viewModel.expenses.collect { expAdapter.submit(it) } }
                launch { viewModel.orders.collect { updateChart(it) } }
            }
        }

        // Unread messages badge
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.chats.collect { threads ->
                    val unread = threads.count { it.unread_for_admin }
                    binding.tvMessagesBadge.text = if (unread > 99) "99+" else unread.toString()
                    binding.tvMessagesBadge.visibility =
                        if (unread > 0) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun updateLiveReport(todayOrders: Int, todaySales: Double) {
        val prodSales = mutableMapOf<String, Int>()
        val userSpend = mutableMapOf<String, Double>()
        viewModel.orders.value.forEach { o ->
            if (o.status != "cancelled" && o.status != "refunded") {
                o.items.forEach { prodSales[it.id] = (prodSales[it.id] ?: 0) + it.qty }
            }
            if (o.status == "delivered" && o.user_id != "guest") {
                userSpend[o.user_id] = (userSpend[o.user_id] ?: 0.0) + o.total_amount
            }
        }
        val prodMap = viewModel.products.value.associateBy { it.id }
        val userMap = viewModel.users.value.associateBy { it.id }

        val topProds = prodSales.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (pid, qty) -> prodMap[pid]?.let { "• ${it.title} ($qty টি)" } }
            .joinToString("\n").ifEmpty { "ডেটা নেই" }

        val vipUsers = userSpend.entries.sortedByDescending { it.value }.take(3)
            .mapNotNull { (uid, amt) -> userMap[uid]?.let { "• ${it.name} (৳${amt.toInt()})" } }
            .joinToString("\n").ifEmpty { "ডেটা নেই" }

        val lowStock = viewModel.products.value.filter { it.stock < 5 }.take(4)
            .joinToString("\n") { "• ${it.title} (স্টক: ${it.stock})" }
            .ifEmpty { "সব প্রোডাক্টের স্টক ঠিক আছে" }

        binding.tvLiveReport.text =
            "আজকের অর্ডার: $todayOrders টি | আজকের বিক্রয়: ৳${todaySales.toInt()}\n\n" +
                "🔥 টপ সেলিং:\n$topProds\n\n👑 VIP কাস্টমার:\n$vipUsers\n\n⚠️ লো স্টক:\n$lowStock"
    }

    private fun updateChart(orders: List<Order>) {
        val grouped = orders
            .filter { it.status != "cancelled" && it.status != "refunded" && it.created_at.length >= 10 }
            .groupBy { it.created_at.substring(0, 10) }
            .toSortedMap().entries.toList().takeLast(7)
        val entries = grouped.mapIndexed { idx, e ->
            Entry(idx.toFloat(), e.value.sumOf { it.total_amount }.toFloat())
        }
        val ds = LineDataSet(entries.ifEmpty { listOf(Entry(0f, 0f)) }, "বিক্রয় (৳)").apply {
            color = requireContext().getColor(R.color.palette_gold)
            setCircleColor(requireContext().getColor(R.color.palette_gold))
            lineWidth = 2.5f
            setDrawFilled(true)
            fillColor = requireContext().getColor(R.color.palette_mint)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }
        binding.salesChart.apply {
            data = LineData(ds)
            description.isEnabled = false
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private class ExpenseAdapter(private val onDelete: (Expense) -> Unit) :
    RecyclerView.Adapter<ExpenseAdapter.VH>() {

    private var list = emptyList<Expense>()

    fun submit(items: List<Expense>) {
        list = items
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemSimpleRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemSimpleRowBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = list.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val e = list[pos]
        h.b.tvRowTitle.text = e.title
        h.b.tvRowSubtitle.text = "৳${e.amount.toInt()} • ${e.created_at.take(10)}"
        h.b.llRowActions.removeAllViews()
        h.b.llRowActions.addView(
            MaterialButton(
                h.b.root.context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "ডিলিট"
                textSize = 11f
                setOnClickListener { onDelete(e) }
            }
        )
    }
}