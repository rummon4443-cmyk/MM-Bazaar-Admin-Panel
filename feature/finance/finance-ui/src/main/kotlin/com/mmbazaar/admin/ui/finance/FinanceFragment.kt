package com.mmbazaar.admin.ui.finance

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.feature.finance.R as FinanceR
import com.mmbazaar.admin.feature.finance.databinding.FragmentFinanceBinding
import com.mmbazaar.admin.feature.finance.databinding.ItemFinanceExpenseBinding
import com.mmbazaar.admin.ui.AdminToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class FinanceFragment : Fragment(FinanceR.layout.fragment_finance) {
    private var _binding: FragmentFinanceBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FinanceViewModel by activityViewModels()
    private var searchQuery = ""
    private var refreshInProgress = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentFinanceBinding.bind(view)

        val adapter = ExpenseListAdapter { expense ->
            AlertDialog.Builder(requireContext())
                .setTitle("খরচ মুছে ফেলবেন?")
                .setMessage("${expense.title} • ৳${expense.amount.toInt()}")
                .setNegativeButton("বাতিল", null)
                .setPositiveButton("ডিলিট") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            viewModel.deleteExpense(expense.id)
                            showMessage("খরচ ডিলিট হয়েছে")
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            showMessage("খরচ ডিলিট হয়নি: ${error.message}", true)
                        }
                    }
                }
                .show()
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "💰 Finance & হিসাব"
        binding.tvSecDescription.text = "সাপ্লায়ার লেজার, App/Web বিক্রি, সিঙ্ক ও ব্যবসার খরচ"
        binding.fabAdd.text = "＋ নতুন খরচ যোগ করুন"
        binding.fabAdd.visibility = View.VISIBLE
        binding.fabAdd.setOnClickListener { showAddExpenseDialog() }
        binding.swipeRefreshList.setOnRefreshListener { refreshFinance() }
        binding.btnSecRefresh.setOnClickListener { refreshFinance() }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            adapter.submit(filterRows(viewModel.expenses.value))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.refreshError.collectLatest { error ->
                if (!error.isNullOrBlank()) showMessage("খরচ লোড হয়নি: $error", true)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.metrics.collectLatest { state ->
                binding.tvFinanceMetrics.text = renderMetrics(state)
                if (!state.error.isNullOrBlank()) showMessage("Finance হিসাব আংশিক লোড হয়েছে: ${state.error}", true)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.expenses.collectLatest { expenses ->
                val filtered = filterRows(expenses)
                adapter.submit(filtered)
                binding.tvSecCount.text = "${expenses.size} টি"
                binding.tvSecEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
                binding.rvSecList.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
                binding.tvSecEmpty.text = if (searchQuery.isBlank()) {
                    "এখনো কোনো খরচ যোগ করা হয়নি"
                } else {
                    "আপনার খোঁজার সঙ্গে মেলে এমন কোনো খরচ পাওয়া যায়নি"
                }
            }
        }
        viewModel.refreshExpenses()
        viewModel.refreshMetrics()
    }

    private fun renderMetrics(state: FinanceMetricsUiState): String = buildString {
        val own = state.ownProductLedger
        val supplier = state.supplierLedger
        val expenses = state.expenseLedger
        val source = state.source
        append("নিজস্ব পণ্য: বিক্রি ৳${money(own.sales)} • ক্রয়মূল্য ৳${money(own.cogs)}")
        append("\nসাপ্লায়ার দেনা: ৳${money(supplier.due)}")
        append(" • আদায়: ৳${money(supplier.collected)} • পাঠানো: ৳${money(supplier.remitted)}")
        append("\nCOD খরচ: পণ্য ৳${money(supplier.productCost)} • ডেলিভারি ৳${money(supplier.deliveryCost)} • অন্যান্য কর্তন ৳${money(supplier.otherDeductions)} • সমন্বয় ৳${money(supplier.adjustments)}")
        append("\nঅন্যান্য ব্যবসায়িক খরচ: ৳${money(expenses.otherExpenses)} • মোট ব্যয়: ৳${money(expenses.totalExpenses)}")
        append("\nমোট বিক্রি: ৳${money(state.totalSales)} • গ্রস লাভ: ৳${money(state.grossProfit)} • নেট লাভ: ৳${money(state.netProfit)}")
        append("\nঅন্যান্য খরচ / বিক্রি: ${String.format(Locale.US, "%.1f", expenses.expenseRatePercent)}%")
        append("\nApp customer-payable: ${source.appOrders} অর্ডার • ৳${money(source.appSales)}")
        append(" | Web customer-payable: ${source.webOrders} অর্ডার • ৳${money(source.webSales)}")
        append("\nসাপ্লায়ার সিঙ্ক: ${state.supplierSyncStatus}")
        if (state.supplierSyncAt.isNotBlank()) append(" • ${state.supplierSyncAt.take(16).replace('T', ' ')}")
        if (state.supplierSyncMessage.isNotBlank()) append("\n${state.supplierSyncMessage}")
        if (state.isLoading) append("\nহিসাব আপডেট হচ্ছে…")
    }

    private fun money(value: Double): String =
        String.format(Locale.US, "%,.0f", value.takeIf { it.isFinite() } ?: 0.0)

    private fun filterRows(expenses: List<com.mmbazaar.admin.data.model.Expense>) =
        if (searchQuery.isBlank()) expenses.sortedByDescending { it.created_at }
        else expenses.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.created_at.contains(searchQuery, ignoreCase = true) ||
                it.amount.toString().contains(searchQuery)
        }.sortedByDescending { it.created_at }

    private fun refreshFinance() {
        if (refreshInProgress) return
        refreshInProgress = true
        binding.swipeRefreshList.isRefreshing = true
        binding.btnSecRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.refreshExpenses().join()
                viewModel.refreshMetrics().join()
            } finally {
                _binding?.swipeRefreshList?.isRefreshing = false
                _binding?.btnSecRefresh?.isEnabled = true
                refreshInProgress = false
            }
        }
    }

    private fun showAddExpenseDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }
        val title = EditText(requireContext()).apply {
            hint = "খরচের বিবরণ *"
            isSingleLine = true
        }
        val amount = EditText(requireContext()).apply {
            hint = "টাকার পরিমাণ *"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            isSingleLine = true
        }
        container.addView(title, LinearLayout.LayoutParams(-1, dp(52)))
        container.addView(amount, LinearLayout.LayoutParams(-1, dp(52)))
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("নতুন খরচ যোগ করুন")
            .setView(container)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("যোগ করুন", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = title.text.toString().trim()
                val value = amount.text.toString().toDoubleOrNull() ?: 0.0
                if (name.isBlank() || !value.isFinite() || value <= 0.0) {
                    if (name.isBlank()) title.error = "খরচের বিবরণ লিখুন"
                    if (!value.isFinite() || value <= 0.0) amount.error = "সঠিক টাকার পরিমাণ দিন"
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.addExpense(name, value)
                        showMessage("খরচ যোগ হয়েছে")
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        showMessage("খরচ যোগ হয়নি: ${error.message}", true)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showMessage(message: String, isError: Boolean = false) {
        _binding?.let { AdminToast.show(it.root, message, isError) }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

private class ExpenseListAdapter(
    private val onDelete: (com.mmbazaar.admin.data.model.Expense) -> Unit
) : RecyclerView.Adapter<ExpenseListAdapter.ViewHolder>() {
    private var items = emptyList<com.mmbazaar.admin.data.model.Expense>()

    fun submit(expenses: List<com.mmbazaar.admin.data.model.Expense>) {
        items = expenses
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemFinanceExpenseBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemFinanceExpenseBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val expense = items[position]
        with(holder.binding) {
            tvRowTitle.text = expense.title
            tvRowSubtitle.text = "৳${expense.amount.toInt()} • ${expense.created_at.take(10)}"
            tvRowBadge.visibility = View.GONE
            ivThumb.visibility = View.GONE
            llRowActions.removeAllViews()
            val deleteButton = MaterialButton(
                root.context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "ডিলিট"
                textSize = 11f
                isAllCaps = false
                setOnClickListener { onDelete(expense) }
            }
            llRowActions.addView(deleteButton, LinearLayout.LayoutParams(-2, -2))
        }
    }
}
