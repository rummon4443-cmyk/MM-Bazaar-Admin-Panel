package com.mmbazaar.admin.ui.operations

import android.app.AlertDialog
import android.os.Bundle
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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.StaffMember
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Feature-owned Staff and Activity Log screens. Existing section keys remain unchanged. */
class OperationsListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val operationsViewModel: OperationsViewModel by activityViewModels()
    private var listJob: Job? = null
    private var sectionKey: String = "staff"
    private var searchQuery: String = ""

    companion object {
        fun newInstance(key: String) = OperationsListFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        sectionKey = arguments?.getString("KEY") ?: "staff"
        val isStaff = sectionKey == "staff"

        binding.tvSecHeader.text = if (isStaff) "👔 স্টাফ তালিকা" else "📝 অ্যাক্টিভিটি লগ"
        binding.tvSecDescription.text = if (isStaff) {
            "স্টাফ অ্যাকাউন্ট, অ্যাক্সেস রোল ও সক্রিয়তা পরিচালনা করুন"
        } else {
            "অ্যাডমিন প্যানেলের সাম্প্রতিক কার্যক্রম দেখুন"
        }
        binding.fabAdd.visibility = if (isStaff) View.VISIBLE else View.GONE
        binding.fabAdd.setOnClickListener { showStaffDialog(null) }

        val adapter = OperationsRowAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isNotBlank()) {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো তথ্য পাওয়া যায়নি"
            } else if (isStaff) {
                "এখনো কোনো স্টাফ যোগ করা হয়নি"
            } else {
                "এখনো কোনো অ্যাক্টিভিটি লগ নেই"
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }

        binding.swipeRefreshList.setOnRefreshListener { refreshData() }
        binding.btnSecRefresh.setOnClickListener { refreshData() }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim().orEmpty()
            renderCurrent(adapter)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    operationsViewModel.toastEvent.collect { (message, isError) ->
                        _binding?.let { AdminUtils.showFeedback(it.root, message, isError) }
                    }
                }
                launch {
                    if (isStaff) operationsViewModel.ensureStaffLoaded()
                    else operationsViewModel.ensureActivityLogsLoaded()
                    renderCurrent(adapter)
                    if (isStaff) operationsViewModel.staff.collect { renderCurrent(adapter) }
                    else operationsViewModel.activityLogs.collect { renderCurrent(adapter) }
                }
            }
        }
    }

    private fun renderCurrent(adapter: OperationsRowAdapter) {
        val rows = if (sectionKey == "staff") {
            operationsViewModel.staff.value.map { staff ->
                OperationsRow(
                    title = staff.name + if (staff.is_active) "" else " (ব্লকড)",
                    subtitle = "📧 ${staff.email} • ${staff.role}",
                    actions = listOf(
                        "এডিট" to { showStaffDialog(staff) },
                        (if (staff.is_active) "ব্লক" else "আনব্লক") to {
                            val action = if (staff.is_active) "ব্লক" else "আনব্লক"
                            AlertDialog.Builder(requireContext())
                                .setTitle("স্টাফ $action")
                                .setMessage("${staff.name}-এর স্টাফ অ্যাকাউন্ট $action করবেন?")
                                .setNegativeButton("বাতিল", null)
                                .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                                    operationsViewModel.runStaffTask("স্টাফ অ্যাকাউন্ট আপডেট হয়েছে") {
                                        operationsViewModel.toggleBlockStaff(staff.id, !staff.is_active)
                                    }
                                }.show()
                        }
                    )
                )
            }
        } else {
            operationsViewModel.activityLogs.value.map { log ->
                OperationsRow(log.action, "${log.by} • ${log.at.take(16)}")
            }
        }
        val filtered = if (searchQuery.isBlank()) rows else rows.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
        adapter.submit(filtered)
    }

    private fun refreshData() {
        binding.swipeRefreshList.isRefreshing = true
        binding.btnSecRefresh.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                if (sectionKey == "staff") operationsViewModel.refreshStaff()
                else operationsViewModel.refreshActivityLogs()
            }.onFailure {
                _binding?.let { b -> AdminUtils.showFeedback(b.root, "রিফ্রেশ করা যায়নি: ${it.message}", true) }
            }.onSuccess {
                _binding?.let { b -> AdminUtils.showFeedback(b.root, "তালিকা আপডেট হয়েছে") }
            }
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun showStaffDialog(staff: StaffMember?) {
        val context = requireContext()
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        fun field(hintText: String, value: String = "", inputType: Int = android.text.InputType.TYPE_CLASS_TEXT): EditText {
            val input = EditText(context).apply {
                hint = hintText
                setText(value)
                this.inputType = inputType
                textSize = 14f
                isSingleLine = true
            }
            container.addView(input, LinearLayout.LayoutParams(-1, dp(52)))
            return input
        }
        val name = field("স্টাফের নাম *", staff?.name.orEmpty())
        val email = field("ইমেইল *", staff?.email.orEmpty(),
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        email.isEnabled = staff == null
        val password = field(
            if (staff == null) "পাসওয়ার্ড * (কমপক্ষে ৬ অক্ষর)" else "পাসওয়ার্ড (এডিটে প্রয়োজন নেই)",
            "",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        password.isEnabled = staff == null
        container.addView(TextView(context).apply {
            text = "অ্যাক্সেস রোল"
            textSize = 12f
            setPadding(dp(2), dp(8), dp(2), dp(4))
        })
        val roles = listOf("manager", "order_manager", "product_manager")
        val role = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, roles)
            staff?.let { setSelection(roles.indexOf(it.role).coerceAtLeast(0)) }
        }
        container.addView(role, LinearLayout.LayoutParams(-1, dp(48)))

        val dialog = AlertDialog.Builder(context)
            .setTitle(if (staff == null) "নতুন স্টাফ" else "স্টাফ এডিট")
            .setView(container)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সেভ", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val staffName = name.text.toString().trim()
                val staffEmail = email.text.toString().trim()
                val pass = password.text.toString()
                val error = when {
                    staffName.isBlank() -> "স্টাফের নাম লিখুন।"
                    staff == null && !android.util.Patterns.EMAIL_ADDRESS.matcher(staffEmail).matches() -> "সঠিক ইমেইল ঠিকানা দিন।"
                    staff == null && pass.length < 6 -> "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                    else -> null
                }
                if (error != null) {
                    name.error = if (staffName.isBlank()) error else null
                    if (staff == null && !android.util.Patterns.EMAIL_ADDRESS.matcher(staffEmail).matches()) email.error = error
                    if (staff == null && pass.length < 6) password.error = error
                    return@setOnClickListener
                }
                operationsViewModel.runStaffTask("স্টাফ তথ্য সেভ হয়েছে") {
                    operationsViewModel.saveStaff(staff?.id, staffName, staffEmail, pass, role.selectedItem.toString())
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        listJob?.cancel()
        _binding = null
        super.onDestroyView()
    }
}

private data class OperationsRow(
    val title: String,
    val subtitle: String,
    val actions: List<Pair<String, () -> Unit>> = emptyList()
)

private class OperationsRowAdapter(
    private val onCountChanged: (Int) -> Unit
) : RecyclerView.Adapter<OperationsRowAdapter.Holder>() {
    private var rows: List<OperationsRow> = emptyList()
    fun submit(value: List<OperationsRow>) {
        rows = value
        notifyDataSetChanged()
        onCountChanged(rows.size)
    }
    class Holder(val binding: ItemSimpleRowBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )
    override fun getItemCount() = rows.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = rows[position]
        with(holder.binding) {
            tvRowTitle.text = row.title
            tvRowSubtitle.text = row.subtitle
            ivThumb.visibility = View.GONE
            tvRowBadge.visibility = View.GONE
            llRowActions.removeAllViews()
            row.actions.forEach { (label, action) ->
                val button = MaterialButton(root.context, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = label
                    textSize = 11f
                    isAllCaps = false
                    minWidth = 0
                    minHeight = (38 * root.resources.displayMetrics.density).toInt()
                    setOnClickListener { action() }
                }
                llRowActions.addView(button, LinearLayout.LayoutParams(-2, -2).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
        }
    }
}
