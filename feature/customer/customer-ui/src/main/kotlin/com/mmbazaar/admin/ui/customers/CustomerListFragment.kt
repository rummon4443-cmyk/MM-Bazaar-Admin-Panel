package com.mmbazaar.admin.ui.customers

import com.mmbazaar.admin.ui.AdminToast
import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.ChatThread
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CustomerListFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    private val viewModel: CustomerViewModel by activityViewModels()
    private var searchQuery = ""
    private var refreshJob: Job? = null
    private var refreshInProgress = false

    companion object {
        fun newInstance(key: String): Fragment = if (key == "chats") WhatsAppChatFragment() else CustomerListFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)
        val key = arguments?.getString("KEY") ?: return
        if (key !in setOf("users", "reviews", "chats")) {
            parentFragmentManager.popBackStack()
            return
        }

        val adapter = CustomerRowAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (searchQuery.isNotBlank()) {
                "আপনার খোঁজার সঙ্গে মেলে এমন কোনো তথ্য পাওয়া যায়নি"
            } else {
                when (key) {
                    "users" -> "এখনো কোনো কাস্টমার পাওয়া যায়নি"
                    "reviews" -> "এখনো কোনো রিভিউ পাওয়া যায়নি"
                    else -> "এখনো কোনো কাস্টমার চ্যাট নেই"
                }
            }
        }
        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.tvSecHeader.text = when (key) {
            "users" -> "👥 কাস্টমার (রেজিস্টার্ড + গেস্ট)"
            "reviews" -> "⭐ রিভিউ"
            else -> "💬 লাইভ চ্যাট ইনবক্স"
        }
        binding.tvSecDescription.text = when (key) {
            "users" -> "কাস্টমার, গেস্ট অর্ডার ও অ্যাকাউন্ট স্ট্যাটাস দেখুন"
            "reviews" -> "রিভিউয়ের উত্তর দিন এবং অনুপযুক্ত রিভিউ সরান"
            else -> "কাস্টমারের সঙ্গে সরাসরি কথোপকথন পরিচালনা করুন"
        }
        binding.fabAdd.visibility = View.GONE
        binding.swipeRefreshList.setOnRefreshListener { refresh(key) }
        binding.btnSecRefresh.setOnClickListener { refresh(key) }
        binding.etSecSearch.doAfterTextChanged {
            searchQuery = it?.toString()?.trim()?.lowercase().orEmpty()
            refreshCurrent(key, adapter)
        }
        refreshCurrent(key, adapter)
        viewModel.refreshCustomerData()
    }

    private fun refresh(key: String) {
        if (refreshInProgress) return
        refreshInProgress = true
        _binding?.swipeRefreshList?.isRefreshing = true
        _binding?.btnSecRefresh?.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                when (key) {
                    "users" -> viewModel.refreshUsers().join()
                    "reviews" -> viewModel.refreshReviews().join()
                    "chats" -> viewModel.refreshChats().join()
                }
            }.onFailure { showMessage("রিফ্রেশ করা যায়নি: ${it.message}", true) }
            refreshInProgress = false
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun refreshCurrent(key: String, adapter: CustomerRowAdapter) {
        refreshJob?.cancel()
        refreshJob = viewLifecycleOwner.lifecycleScope.launch {
            when (key) {
                "users" -> kotlinx.coroutines.flow.combine(viewModel.users, viewModel.orders) { users, orders ->
                    val merged = users.toMutableList()
                    orders.forEach { order ->
                        if (merged.none { it.id == order.user_id || (order.phone.isNotBlank() && it.phone == order.phone) }) {
                            merged.add(
                                AppUser(
                                    id = order.user_id.ifBlank { order.phone },
                                    name = order.customer_name.ifBlank { "গেস্ট" },
                                    phone = order.phone,
                                    isGuest = true
                                )
                            )
                        }
                    }
                    merged
                }.collectLatest { users ->
                    adapter.submit(filterRows(users.map { user ->
                        val actions = mutableListOf("📋 অর্ডার" to { showCustomerOrders(user) })
                        if (!user.isGuest) {
                            actions.add((if (user.is_blocked) "আনব্লক" else "ব্লক") to {
                                val action = if (user.is_blocked) "আনব্লক" else "ব্লক"
                                AlertDialog.Builder(requireContext())
                                    .setTitle("কাস্টমার $action")
                                    .setMessage("${user.name}-কে $action করবেন?")
                                    .setNegativeButton("বাতিল", null)
                                    .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                                        viewLifecycleOwner.lifecycleScope.launch {
                                            runCatching { viewModel.toggleBlockUser(user.id, user.is_blocked) }
                                                .onSuccess {
                                                    viewModel.refreshUsers()
                                                    showMessage("কাস্টমার স্ট্যাটাস আপডেট হয়েছে")
                                                }
                                                .onFailure { showMessage("ব্যর্থ: ${it.message}", true) }
                                        }
                                    }.show()
                            })
                        }
                        CustomerRow(
                            "${user.name}${if (user.is_blocked) " (ব্লকড)" else ""}",
                            "📞 ${user.phone} • ⭐${user.loyalty_points}",
                            badge = if (user.isGuest) "গেস্ট" else null,
                            actions = actions
                        )
                    }))
                }
                "reviews" -> kotlinx.coroutines.flow.combine(viewModel.reviews, viewModel.products) { reviews, products ->
                    reviews to products.associateBy { it.id }
                }.collectLatest { (reviews, products) ->
                    adapter.submit(filterRows(reviews.map { review ->
                        CustomerRow(
                            "${review.user_name} (${"⭐".repeat(review.rating.toInt().coerceIn(0, 5))})",
                            "পণ্য: ${products[review.product_id]?.title ?: "অজানা"}\n${review.text}${if (!review.reply.isNullOrBlank()) "\n💬 উত্তর: ${review.reply}" else ""}",
                            actions = listOf(
                                "💬 উত্তর" to { showReviewReply(review.id) },
                                "ডিলিট" to { confirmDeleteReview(review.id, review.product_id) }
                            )
                        )
                    }))
                }
                "chats" -> viewModel.chats.collectLatest { chats ->
                    adapter.submit(filterRows(chats.map { chat ->
                        CustomerRow(
                            chat.user_name.ifBlank { "Customer" },
                            chat.last_message.ifBlank { "মেসেজ নেই" },
                            badge = if (chat.unread_for_admin) "New" else null,
                            onRowClick = { openChatDialog(chat) }
                        )
                    }))
                }
            }
        }
    }

    private fun filterRows(rows: List<CustomerRow>) = if (searchQuery.isBlank()) rows else rows.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
            it.subtitle.contains(searchQuery, ignoreCase = true) ||
            it.badge?.contains(searchQuery, ignoreCase = true) == true
    }

    private fun showCustomerOrders(user: AppUser) {
        val orders = viewModel.orders.value.filter {
            it.user_id == user.id || (user.phone.isNotBlank() && it.phone == user.phone)
        }
        val message = if (orders.isEmpty()) "কোনো অর্ডার নেই" else orders.joinToString("\n\n") {
            "#${it.id.take(8)} • ৳${it.total_amount.toInt()} (${it.status})"
        }
        AlertDialog.Builder(requireContext())
            .setTitle("${user.name} - অর্ডার (${orders.size})")
            .setMessage(message)
            .setPositiveButton("বন্ধ", null)
            .show()
    }

    private fun showReviewReply(reviewId: String) {
        val input = EditText(requireContext()).apply {
            hint = "রিভিউয়ের উত্তর লিখুন"
            minLines = 2
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        AlertDialog.Builder(requireContext())
            .setTitle("রিভিউয়ের উত্তর")
            .setView(input)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সেভ", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val reply = input.text.toString().trim()
                        if (reply.isBlank()) {
                            input.error = "উত্তর লিখুন"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        viewLifecycleOwner.lifecycleScope.launch {
                            runCatching { viewModel.replyReview(reviewId, reply) }
                                .onSuccess {
                                    viewModel.refreshReviews()
                                    showMessage("উত্তর সেভ হয়েছে")
                                }
                                .onFailure { showMessage("ব্যর্থ: ${it.message}", true) }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun confirmDeleteReview(reviewId: String, productId: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("রিভিউ ডিলিট")
            .setMessage("এই রিভিউটি স্থায়ীভাবে মুছে ফেলবেন?")
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { viewModel.deleteReview(reviewId, productId) }
                        .onSuccess {
                            viewModel.refreshReviews()
                            showMessage("রিভিউ ডিলিট হয়েছে")
                        }
                        .onFailure { showMessage("ব্যর্থ: ${it.message}", true) }
                }
            }.show()
    }

    private fun openChatDialog(chat: ChatThread) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { viewModel.markChatRead(chat.id) }
            viewModel.refreshChats()
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val list = ListView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(360))
            dividerHeight = dp(1)
            isNestedScrollingEnabled = true
        }
        container.addView(list)
        val messageInput = EditText(requireContext()).apply {
            hint = "মেসেজ লিখুন *"
            minLines = 2
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        container.addView(messageInput, LinearLayout.LayoutParams(-1, -2))
        var pollingJob: Job? = null
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("💬 ${chat.user_name}")
            .setView(container)
            .setPositiveButton("পাঠান", null)
            .setNegativeButton("বন্ধ", null)
            .create()
        dialog.setOnDismissListener { pollingJob?.cancel() }
        dialog.show()
        pollingJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive && dialog.isShowing) {
                runCatching {
                    val messages = viewModel.fetchChatMessages(chat.id)
                    val rows = messages.map {
                        "${if (it.sender_id == "admin") "🟢 আপনি: " else "👤 কাস্টমার: "}${it.text}"
                    }
                    list.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, rows)
                    if (rows.isNotEmpty()) list.setSelection(rows.lastIndex)
                }
                delay(3000)
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val text = messageInput.text.toString().trim()
            if (text.isBlank()) {
                messageInput.error = "মেসেজ লিখুন"
                return@setOnClickListener
            }
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { viewModel.sendAdminChat(chat.id, text) }
                    .onSuccess {
                        messageInput.text.clear()
                        showMessage("মেসেজ পাঠানো হয়েছে")
                        viewModel.refreshChats()
                    }
                    .onFailure { showMessage("মেসেজ পাঠানো যায়নি: ${it.message}", true) }
            }
        }
    }

    private fun showMessage(message: String, isError: Boolean = false) {
        AdminToast.show(binding.root, message, isError)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        refreshJob?.cancel()
        super.onDestroyView()
        _binding = null
    }
}

private data class CustomerRow(
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val badge: String? = null,
    val actions: List<Pair<String, () -> Unit>> = emptyList(),
    val onRowClick: (() -> Unit)? = null
)

private class CustomerRowAdapter(
    private val onCountChanged: (Int) -> Unit
) : RecyclerView.Adapter<CustomerRowAdapter.ViewHolder>() {
    private var items = emptyList<CustomerRow>()

    fun submit(rows: List<CustomerRow>) {
        items = rows
        notifyDataSetChanged()
        onCountChanged(rows.size)
    }

    inner class ViewHolder(val binding: ItemSimpleRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemSimpleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = items[position]
        with(holder.binding) {
            tvRowTitle.text = row.title
            tvRowSubtitle.text = row.subtitle
            ivThumb.visibility = if (row.imageUrl == null) View.GONE else View.VISIBLE
            tvRowBadge.visibility = if (row.badge == null) View.GONE else View.VISIBLE
            tvRowBadge.text = row.badge
            tvRowBadge.setTextColor(android.graphics.Color.WHITE)
            tvRowBadge.setBackgroundColor(android.graphics.Color.rgb(190, 55, 55))
            llRowActions.removeAllViews()
            row.actions.forEach { (label, action) ->
                val button = MaterialButton(
                    root.context,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = label
                    textSize = 11f
                    isAllCaps = false
                    cornerRadius = (12 * root.resources.displayMetrics.density).toInt()
                    insetTop = 0
                    insetBottom = 0
                    minWidth = 0
                    minHeight = (38 * root.resources.displayMetrics.density).toInt()
                    setPadding(
                        (12 * root.resources.displayMetrics.density).toInt(), 0,
                        (12 * root.resources.displayMetrics.density).toInt(), 0
                    )
                    setOnClickListener { action() }
                }
                llRowActions.addView(button, LinearLayout.LayoutParams(-2, -2).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
            root.isClickable = row.onRowClick != null
            root.setOnClickListener { row.onRowClick?.invoke() }
        }
    }
}
