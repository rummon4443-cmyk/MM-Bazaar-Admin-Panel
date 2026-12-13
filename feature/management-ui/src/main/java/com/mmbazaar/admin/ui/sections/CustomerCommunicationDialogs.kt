package com.mmbazaar.admin.ui.sections

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.FragmentSettingsBinding
import com.mmbazaar.admin.presentation.databinding.FragmentTogglesBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.doubleOrNull



internal fun ManagementListFragment.showCustomerOrders(u: AppUser) {
        val list = viewModel.orders.value.filter { it.user_id == u.id || (u.phone.isNotBlank() && it.phone == u.phone) }
        val msg = if (list.isEmpty()) "কোনো অর্ডার নেই" else list.joinToString("\n\n") { "#${it.id.take(8)} • ৳${it.total_amount.toInt()} (${it.status})" }
        AlertDialog.Builder(requireContext()).setTitle("${u.name} - অর্ডার (${list.size})").setMessage(msg).setPositiveButton("বন্ধ", null).show()
    }

internal fun ManagementListFragment.showStaffDialog(s: StaffMember?) {
        val box = formContainer()
        val name = supplierField(box, "স্টাফের নাম *", s?.name ?: "")
        val email = supplierField(box, "ইমেইল *", s?.email ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        email.isEnabled = s == null
        val password = supplierField(
            box, if (s == null) "পাসওয়ার্ড * (কমপক্ষে ৬ অক্ষর)" else "পাসওয়ার্ড (এডিটে প্রয়োজন নেই)", "",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        password.isEnabled = s == null
        val roles = listOf("manager", "order_manager", "product_manager")
        val role = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, roles)
            s?.let { setSelection(roles.indexOf(it.role).coerceAtLeast(0)) }
        }
        box.addView(TextView(requireContext()).apply {
            text = "অ্যাক্সেস রোল"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        box.addView(role, LinearLayout.LayoutParams(-1, dp(50)))
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (s == null) "নতুন স্টাফ" else "স্টাফ এডিট").setView(formScroll(box)),
            validate = {
                when {
                    name.text.toString().trim().isBlank() -> "স্টাফের নাম লিখুন।"
                    s == null && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.text.toString().trim()).matches() -> "সঠিক ইমেইল ঠিকানা দিন।"
                    s == null && password.text.toString().length < 6 -> "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("স্টাফ তথ্য সেভ হয়েছে", "staff") {
                    operationsViewModel.saveStaff(
                        s?.id,
                        name.text.toString().trim(),
                        email.text.toString().trim(),
                        password.text.toString(),
                        role.selectedItem.toString()
                    )
                }
            }
        )
    }

internal fun ManagementListFragment.openChatDialog(chat: ChatThread) {
        viewModel.runTask("চ্যাট লোড হয়েছে", "chats") { customerViewModel.markChatRead(chat.id) }
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val lv = ListView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(360))
            dividerHeight = dp(1)
            isNestedScrollingEnabled = true
        }
        box.addView(lv)
        val et = supplierField(box, "মেসেজ লিখুন *", "", multiline = true)

        val job = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                runCatching {
                    val msgs = customerViewModel.fetchChatMessages(chat.id)
                    val items = msgs.map { "${if (it.sender_id == "admin") "🟢 আপনি: " else "👤 কাস্টমার: "}${it.text}" }
                    lv.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, items)
                    if (items.isNotEmpty()) lv.setSelection(items.lastIndex)
                }
                delay(3000)
            }
        }
        val dlg = AlertDialog.Builder(requireContext()).setTitle("💬 ${chat.user_name}")
            .setView(box).setPositiveButton("পাঠান", null)
            .setNegativeButton("বন্ধ") { d, _ -> job.cancel(); d.dismiss() }
            .setOnDismissListener { job.cancel() }.create()
        dlg.show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val txt = et.text.toString().trim()
            if (txt.isBlank()) {
                et.error = "মেসেজ লিখুন"
                return@setOnClickListener
            }
            et.error = null
            et.text.clear()
            viewModel.runTask("মেসেজ পাঠানো হয়েছে", "chats") {
                customerViewModel.sendAdminChat(chat.id, txt)
            }
        }
    }
