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



internal fun ManagementListFragment.showSimpleInput(title: String, onOk: (String) -> Unit) {
        val box = formContainer()
        val input = supplierField(box, "আপনার উত্তর *", "", multiline = true)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(title).setView(formScroll(box)),
            validate = {
                if (input.text.toString().trim().isBlank()) "উত্তর লিখুন।" else null
            },
            onSave = { onOk(input.text.toString().trim()) }
        )
    }

internal fun ManagementListFragment.openResellhatDashboard(supplierId: String) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, com.mmbazaar.admin.ui.sections.SupplierDashboardFragment.newInstance(supplierId))
            .addToBackStack("resellhat-dashboard")
            .commit()
    }

internal fun ManagementListFragment.showResellhatResetConfirmation(s: Supplier) {
        val message = TextView(requireContext()).apply {
            text = "Resell Hat-এর বর্তমান পেমেন্ট/ব্যালেন্স হিসাব রিসেট হবে। এই কাজটি করার আগে নিশ্চিত হয়ে নিন।"
            textSize = 14f
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setLineSpacing(dp(4).toFloat(), 1f)
            setPadding(dp(22), dp(12), dp(22), dp(12))
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("ব্যালেন্স রিসেট নিশ্চিত করুন")
            .setView(message)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("রিসেট করুন") { _, _ ->
                viewModel.runTask("ব্যালেন্স রিসেট", "suppliers") {
                    viewModel.repo.resetSupplierBalance(s.id)
                }
            }
            .show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(190, 55, 55))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
    }

internal fun ManagementListFragment.dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

internal fun ManagementListFragment.showSupplierDialog(s: Supplier?) {
        val isResellhat = s?.id == "fw2EDBdANABh1eilCTXd" ||
            s?.name?.contains("resell", ignoreCase = true) == true
        val box = formContainer()
        val name = supplierField(box, "সাপ্লায়ারের নাম *", s?.name ?: "")
        val phone = supplierField(box, "ফোন নম্বর", s?.phone ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val whatsapp = supplierField(box, "WhatsApp নম্বর", s?.whatsapp ?: "", android.text.InputType.TYPE_CLASS_PHONE)
        val address = supplierField(box, "ঠিকানা", s?.address ?: "", multiline = true)
        val apiKey = supplierField(box, "API Key", s?.api_key ?: "")
        val endpoint = supplierField(box, "API Endpoint", s?.api_endpoint ?: "")
        val profit = supplierField(
            box, "লাভের হার (%)", (s?.profit_percent ?: 30.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        if (isResellhat) {
            box.addView(TextView(requireContext()).apply {
                text = "প্রাইসিং নিয়ম: ক্রয়মূল্য + নির্ধারিত লাভ (%); অতিরিক্ত ডেলিভারি চার্জ যোগ হবে না।"
                textSize = 12f
                setTextColor(android.graphics.Color.rgb(23, 107, 80))
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_glass_card)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }
        val delivery = if (isResellhat) null else supplierField(
            box, "ডেলিভারি চার্জ (৳)", (s?.delivery_cost ?: 130.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        showValidatedForm(
            AlertDialog.Builder(requireContext())
                .setTitle(if (s == null) "নতুন সাপ্লায়ার" else "সাপ্লায়ার এডিট")
                .setView(formScroll(box)),
            validate = {
                val profitValue = profit.text.toString().toDoubleOrNull()
                val deliveryValue = delivery?.text?.toString()?.toDoubleOrNull()
                val apiEndpoint = endpoint.text.toString().trim()
                when {
                    name.text.toString().trim().isBlank() -> "সাপ্লায়ারের নাম লিখুন।"
                    profitValue == null || profitValue < 0 -> "লাভের হার শূন্য বা তার বেশি দিন।"
                    delivery != null && (deliveryValue == null || deliveryValue < 0) -> "ডেলিভারি চার্জ শূন্য বা তার বেশি দিন।"
                    apiEndpoint.isNotBlank() && !android.util.Patterns.WEB_URL.matcher(apiEndpoint).matches() -> "সঠিক API Endpoint URL দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("name", name.text.toString().trim())
                    put("phone", phone.text.toString().trim())
                    put("whatsapp", whatsapp.text.toString().trim().ifEmpty { phone.text.toString().trim() })
                    put("address", address.text.toString().trim())
                    put("api_key", apiKey.text.toString().trim())
                    put("api_endpoint", endpoint.text.toString().trim())
                    put("profit_percent", profit.text.toString().toDoubleOrNull() ?: 30.0)
                    put("delivery_cost", if (isResellhat) 0.0 else delivery?.text?.toString()?.toDoubleOrNull() ?: 130.0)
                    put("updated_at", AdminUtils.nowIso())
                    if (s == null) {
                        put("total_paid", 0.0)
                        put("payment_history", buildJsonArray {})
                        put("created_at", AdminUtils.nowIso())
                    }
                }
                viewModel.runTask("সাপ্লায়ার সেভ হয়েছে", "suppliers") { viewModel.repo.saveSupplier(s?.id, payload) }
            }
        )
    }


internal fun ManagementListFragment.showSupplierLedgerDialog(s: Supplier) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { viewModel.repo.fetchSupplierSettlement(s.id) }
                .onSuccess { ledger ->
                    fun amount(key: String) = ledger[key]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    val summary = "কাস্টমারের কাছ থেকে আদায়: ৳${amount("collected_total").toInt()}\n" +
                        "পণ্যের আসল দাম: ৳${amount("product_cost_total").toInt()}\n" +
                        "সাপ্লায়ারের ডেলিভারি: ৳${amount("delivery_cost_total").toInt()}\n" +
                        "অন্যান্য কর্তন: ৳${amount("other_deductions_total").toInt()}\n" +
                        "রিটার্ন / সমন্বয়: ৳${amount("adjustments_total").toInt()}\n" +
                        "আপনাকে পাঠিয়েছে: ৳${amount("remitted_total").toInt()}\n\n" +
                        "সাপ্লায়ারের কাছে আপনার পাওনা: ৳${amount("outstanding").toInt()}"
                    AlertDialog.Builder(requireContext()).setTitle("সাপ্লায়ার হিসাব • ${s.name}")
                        .setMessage(summary)
                        .setPositiveButton("COD আদায় যোগ") { _, _ -> showSupplierCodDialog(s) }
                        .setNeutralButton("টাকা গ্রহণ যোগ") { _, _ -> showSupplierRemittanceDialog(s, amount("outstanding")) }
                        .setNegativeButton("বন্ধ", null).show()
                }
                .onFailure { viewModel.showMsg("হিসাব লোড হয়নি: ${it.message}", true) }
        }
    }

internal fun ManagementListFragment.showSupplierAdjustmentDialog(s: Supplier) {
        val box = formContainer()
        val orderId = supplierField(box, "সম্পর্কিত অর্ডার ID (ঐচ্ছিক)", "")
        val amount = supplierField(box, "সমন্বয় (৳) *  |  পাওনা বাড়াতে +, কমাতে -", "", 8194)
        val reason = supplierField(box, "কারণ / রিটার্নের বিবরণ *", "", multiline = true)
        showValidatedForm(AlertDialog.Builder(requireContext()).setTitle("রিটার্ন / হিসাব সমন্বয়").setView(formScroll(box)),
            validate = {
                val value = amount.text.toString().toDoubleOrNull()
                when {
                    value == null || value == 0.0 -> "শূন্য ছাড়া সমন্বয়ের পরিমাণ দিন।"
                    reason.text.toString().trim().isBlank() -> "সমন্বয়ের কারণ লিখুন।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("হিসাব সমন্বয় সেভ হয়েছে", "suppliers") {
                    viewModel.repo.recordSupplierAdjustment(s.id, amount.text.toString().toDouble(), orderId.text.toString(), reason.text.toString())
                }
            })
    }

internal fun ManagementListFragment.showSupplierCodDialog(s: Supplier) {
        val box = formContainer()
        box.addView(TextView(requireContext()).apply {
            text = "শুধু সাপ্লায়ারের ডেলিভারি সম্পন্ন এবং কাস্টমারের টাকা বাস্তবে আদায় হওয়ার পর এই হিসাব যোগ করুন।"
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(4), dp(4), dp(4), dp(12))
        })
        val orderId = supplierField(box, "MM BAZAAR অর্ডার ID *", "")
        val ref = supplierField(box, "সাপ্লায়ার অর্ডার রেফারেন্স", "")
        val collected = supplierField(box, "বাস্তবে কাস্টমারের কাছ থেকে আদায় (৳) *", "", 8194)
        val cost = supplierField(box, "পণ্যের আসল দাম (৳) *", "", 8194)
        val delivery = supplierField(box, "সাপ্লায়ারের বাস্তব ডেলিভারি খরচ (৳) *", "", 8194)
        val other = supplierField(box, "অন্যান্য অনুমোদিত কর্তন (৳)", "0", 8194)
        val note = supplierField(box, "নোট", "", multiline = true)
        showValidatedForm(AlertDialog.Builder(requireContext()).setTitle("বাস্তব COD আদায় নিশ্চিত করুন").setView(formScroll(box)),
            validate = {
                val a=collected.text.toString().toDoubleOrNull(); val p=cost.text.toString().toDoubleOrNull()
                val d=delivery.text.toString().toDoubleOrNull(); val o=other.text.toString().toDoubleOrNull()
                when {
                    orderId.text.toString().trim().isBlank() -> "অর্ডার ID দিন।"
                    a == null || p == null || d == null || o == null || listOf(a,p,d,o).any { it < 0 } -> "সব টাকার পরিমাণ সঠিকভাবে দিন।"
                    a-p-d-o < 0 -> "কর্তন আদায় করা টাকার বেশি হতে পারবে না।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("COD হিসাব সেভ হয়েছে", "suppliers") {
                    viewModel.repo.recordSupplierCod(s.id, orderId.text.toString(), ref.text.toString(),
                        collected.text.toString().toDouble(), cost.text.toString().toDouble(),
                        delivery.text.toString().toDouble(), other.text.toString().toDoubleOrNull() ?: 0.0, note.text.toString())
                }
            })
    }

internal fun ManagementListFragment.showSupplierRemittanceDialog(s: Supplier, due: Double) {
        if (due <= 0) { viewModel.showMsg("এখনো সাপ্লায়ারের কাছ থেকে পাওনা নেই।", true); return }
        val box = formContainer()
        val amount = supplierField(box, "আপনি যত টাকা পেয়েছেন (৳) *", "", 8194)
        val ref = supplierField(box, "Transaction ID / রেফারেন্স", "")
        val note = supplierField(box, "নোট", "", multiline = true)
        val methodLabel = TextView(requireContext()).apply {
            text = "পেমেন্ট মাধ্যম"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(47, 59, 78))
            setPadding(dp(2), dp(12), dp(2), dp(7))
        }
        box.addView(methodLabel)
        val methodSpinner = Spinner(requireContext())
        methodSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("বিকাশ", "নগদ", "হাতে নগদ"))
        box.addView(methodSpinner, LinearLayout.LayoutParams(-1, dp(48)))
        val dialog = AlertDialog.Builder(requireContext()).setTitle("সাপ্লায়ার থেকে টাকা গ্রহণ")
            .setView(formScroll(box)).setNegativeButton("বাতিল", null).setPositiveButton("সেভ", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = amount.text.toString().toDoubleOrNull()
                if (value == null || value <= 0 || value > due) {
                    amount.error = "৳${due.toInt()} এর মধ্যে সঠিক পরিমাণ দিন"
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewModel.runTask("টাকা গ্রহণের হিসাব সেভ হয়েছে", "suppliers") {
                    viewModel.repo.recordSupplierRemittance(s.id, value, listOf("bkash", "nagad", "cash")[methodSpinner.selectedItemPosition], ref.text.toString(), note.text.toString())
                }
            }
        }
        dialog.show()
    }

internal fun ManagementListFragment.supplierField(
        parent: LinearLayout,
        label: String,
        value: String,
        inputType: Int = android.text.InputType.TYPE_CLASS_TEXT,
        multiline: Boolean = false
    ): EditText {
        val wrapper = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        wrapper.addView(TextView(requireContext()).apply {
            text = label
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val edit = EditText(requireContext()).apply {
            setText(value)
            this.inputType = inputType
            textSize = 15f
            setTextColor(android.graphics.Color.rgb(31, 41, 55))
            setHintTextColor(android.graphics.Color.rgb(125, 139, 157))
            setPadding(dp(16), dp(14), dp(16), dp(14))
            minHeight = (56 * resources.displayMetrics.density).toInt()
            background = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.bg_login_field)
            if (multiline) {
                minLines = 2
                maxLines = 4
                gravity = android.view.Gravity.TOP or android.view.Gravity.START
            } else isSingleLine = true
        }
        wrapper.addView(edit, LinearLayout.LayoutParams(-1, -2))
        parent.addView(wrapper, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 4 })
        return edit
    }
