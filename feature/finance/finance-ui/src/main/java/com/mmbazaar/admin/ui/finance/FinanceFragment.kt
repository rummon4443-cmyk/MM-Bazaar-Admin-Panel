package com.mmbazaar.admin.ui.finance

import com.mmbazaar.admin.ui.AdminToast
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
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FinanceFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FinanceViewModel by activityViewModels()
    private var searchQuery = ""
    private var refreshInProgress = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)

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
                            showMessage("খরচ ডিলিট হয়নি: ${error.message}")
                        }
                    }
                }
                .show()
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = "💰 খরচ ব্যবস্থাপনা"
        binding.tvSecDescription.text = "ব্যবসার খরচ যোগ করুন, খুঁজুন এবং হিসাবের রেকর্ড পরিচালনা করুন"
        binding.fabAdd.text = "＋ নতুন খরচ যোগ করুন"
        binding.fabAdd.visibility = View.VISIBLE
        binding.fabAdd.setOnClickListener { showAddExpenseDialog() }
        binding.swipeRefreshList.setOnRefreshListener { refreshExpenses() }
        binding.btnSecRefresh.setOnClickListener { refreshExpenses() }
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
            viewModel.expenses.collectLatest { expenses ->
                val filtered = filterRows(expenses)
                adapter.submit(filtered)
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
    }

    private fun filterRows(expenses: List<com.mmbazaar.admin.data.model.Expense>) =
        if (searchQuery.isBlank()) expenses.sortedByDescending { it.created_at }
        else expenses.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.created_at.contains(searchQuery, ignoreCase = true) ||
                it.amount.toString().contains(searchQuery)
        }.sortedByDescending { it.created_at }

    private fun refreshExpenses() {
        if (refreshInProgress) return
        refreshInProgress = true
        binding.swipeRefreshList.isRefreshing = true
        binding.btnSecRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.refreshExpenses().join()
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
                if (name.isBlank() || value <= 0.0) {
                    if (name.isBlank()) title.error = "খরচের বিবরণ লিখুন"
                    if (value <= 0.0) amount.error = "সঠিক টাকার পরিমাণ দিন"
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
                        showMessage("খরচ যোগ হয়নি: ${error.message}")
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showMessage(message: String, isError: Boolean = false) {
        AdminToast.show(binding.root, message, isError)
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

    inner class ViewHolder(val binding: ItemSimpleRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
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
