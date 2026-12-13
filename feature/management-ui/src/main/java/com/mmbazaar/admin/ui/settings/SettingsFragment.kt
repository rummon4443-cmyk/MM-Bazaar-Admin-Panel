package com.mmbazaar.admin.ui.settings

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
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

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val settingsViewModel: SettingsViewModel by viewModels()
    private var isPopulatingSettings = false
    private var hasUnsavedChanges = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)
        setupSectionNavigation()
        setupSettingsSearch()
        setupLivePreview()
        setupDirtyTracking()
        SettingsControlCenter(
            fragment = this,
            data = {
                SettingsControlCenterData(
                    settings = settingsViewModel.settings.value,
                    dashboardStats = settingsViewModel.controlCenterData.value.dashboardStats,
                    products = settingsViewModel.controlCenterData.value.products,
                    orders = settingsViewModel.controlCenterData.value.orders,
                    users = settingsViewModel.controlCenterData.value.users,
                    categories = settingsViewModel.controlCenterData.value.categories,
                    logs = settingsViewModel.controlCenterData.value.logs,
                    isRefreshing = settingsViewModel.controlCenterData.value.isRefreshing
                )
            },
            saveSettings = { updated ->
                settingsViewModel.runTask("SEO সেটিংস সেভ হয়েছে") {
                    settingsViewModel.saveSettings(updated)
                }
            },
            scrollTo = { target ->
                when (target) {
                    "store" -> scrollToSection(binding.sectionStoreProfile)
                    "payment" -> scrollToSection(binding.sectionPaymentConfig)
                    "delivery" -> scrollToSection(binding.sectionDeliveryPricing)
                    "system" -> scrollToSection(binding.sectionSystemControls)
                    "policies" -> scrollToSection(binding.sectionStorePolicies)
                }
            }
        ).bind(view)
        viewLifecycleOwner.lifecycleScope.launch {
            settingsViewModel.messages.collect { message ->
                Toast.makeText(requireContext(), message.text, Toast.LENGTH_SHORT).show()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            settingsViewModel.settings.collect { s ->
                if (hasUnsavedChanges && !isSettingsUiMatching(s)) {
                    updateHealthStatus()
                    return@collect
                }
                isPopulatingSettings = true
                binding.etStoreName.setText(s.store_name)
                binding.etMarquee.setText(s.marquee)
                binding.etPhone.setText(s.phone)
                binding.etWa.setText(s.whatsapp)
                binding.etBkash.setText(s.bkash)
                binding.etNagad.setText(s.nagad)
                binding.etDelIn.setText(s.del_in.toString())
                binding.etDelOut.setText(s.del_out.toString())
                binding.etTax.setText(s.tax.toString())
                binding.etMinOrder.setText(s.min_order.toString())
                binding.etFreeDel.setText(s.free_delivery_threshold.toString())
                binding.swBkashOn.isChecked = s.bkash_on
                binding.swNagadOn.isChecked = s.nagad_on
                binding.swCodOn.isChecked = s.cod_on
                binding.swMaintenance.isChecked = s.maintenance
                binding.swWelcomeEnabled.isChecked = s.auto_welcome_enabled
                binding.etWelcomeMsg.setText(s.auto_welcome_message)
                binding.etPolAbout.setText(s.policy_about)
                binding.etPolReturn.setText(s.policy_return)
                binding.etPolPrivacy.setText(s.policy_privacy)
                isPopulatingSettings = false
                hasUnsavedChanges = false
                updateDirtyIndicator()
                updateHealthStatus()
                updateLivePreview()
            }
        }

        settingsViewModel.refresh()

        binding.btnSaveSettings.setOnClickListener {
            val errors = validateSettings()
            if (errors.isNotEmpty()) {
                binding.tvSettingsHealth.text = "⚠ " + errors.first()
                binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(180, 65, 55))
                settingsViewModel.showMessage(errors.first(), true)
                return@setOnClickListener
            }
            val updated = settingsViewModel.settings.value.copy(
                store_name = binding.etStoreName.text.toString().trim(),
                marquee = binding.etMarquee.text.toString().trim(),
                phone = binding.etPhone.text.toString().trim(),
                whatsapp = binding.etWa.text.toString().trim(),
                bkash = binding.etBkash.text.toString().trim(),
                nagad = binding.etNagad.text.toString().trim(),
                del_in = binding.etDelIn.text.toString().toDoubleOrNull() ?: 60.0,
                del_out = binding.etDelOut.text.toString().toDoubleOrNull() ?: 120.0,
                tax = binding.etTax.text.toString().toDoubleOrNull() ?: 0.0,
                min_order = binding.etMinOrder.text.toString().toDoubleOrNull() ?: 0.0,
                free_delivery_threshold = binding.etFreeDel.text.toString().toDoubleOrNull() ?: 0.0,
                bkash_on = binding.swBkashOn.isChecked,
                nagad_on = binding.swNagadOn.isChecked,
                cod_on = binding.swCodOn.isChecked,
                maintenance = binding.swMaintenance.isChecked,
                auto_welcome_enabled = binding.swWelcomeEnabled.isChecked,
                auto_welcome_message = binding.etWelcomeMsg.text.toString().trim(),
                policy_about = binding.etPolAbout.text.toString(),
                policy_return = binding.etPolReturn.text.toString(),
                policy_privacy = binding.etPolPrivacy.text.toString()
            )
            settingsViewModel.runTask("সব সেটিংস সেভ হয়েছে") {
                settingsViewModel.saveSettings(updated)
            }
        }
    }

    private fun isSettingsUiMatching(s: com.mmbazaar.admin.data.model.GlobalSettings): Boolean {
        fun number(text: CharSequence?) = text?.toString()?.trim()?.toDoubleOrNull()
        return binding.etStoreName.text.toString().trim() == s.store_name &&
            binding.etMarquee.text.toString().trim() == s.marquee &&
            binding.etPhone.text.toString().trim() == s.phone &&
            binding.etWa.text.toString().trim() == s.whatsapp &&
            binding.etBkash.text.toString().trim() == s.bkash &&
            binding.etNagad.text.toString().trim() == s.nagad &&
            number(binding.etDelIn.text) == s.del_in &&
            number(binding.etDelOut.text) == s.del_out &&
            number(binding.etTax.text) == s.tax &&
            number(binding.etMinOrder.text) == s.min_order &&
            number(binding.etFreeDel.text) == s.free_delivery_threshold &&
            binding.swBkashOn.isChecked == s.bkash_on &&
            binding.swNagadOn.isChecked == s.nagad_on &&
            binding.swCodOn.isChecked == s.cod_on &&
            binding.swMaintenance.isChecked == s.maintenance &&
            binding.swWelcomeEnabled.isChecked == s.auto_welcome_enabled &&
            binding.etWelcomeMsg.text.toString().trim() == s.auto_welcome_message &&
            binding.etPolAbout.text.toString() == s.policy_about &&
            binding.etPolReturn.text.toString() == s.policy_return &&
            binding.etPolPrivacy.text.toString() == s.policy_privacy
    }

    private fun setupSectionNavigation() {
        binding.btnNavStore.setOnClickListener { scrollToSection(binding.sectionStoreProfile) }
        binding.btnNavPayment.setOnClickListener { scrollToSection(binding.sectionPaymentConfig) }
        binding.btnNavDelivery.setOnClickListener { scrollToSection(binding.sectionDeliveryPricing) }
        binding.btnNavSystem.setOnClickListener { scrollToSection(binding.sectionSystemControls) }
        binding.btnNavPolicies.setOnClickListener { scrollToSection(binding.sectionStorePolicies) }
        binding.btnNavFeatures.setOnClickListener { scrollToSection(binding.settingsFeatureHub.root) }
    }

    private fun scrollToSection(section: View) {
        binding.settingsScrollView.post {
            binding.settingsScrollView.smoothScrollTo(0, section.top)
        }
    }

    private fun setupSettingsSearch() {
        val sections = listOf(
            binding.settingsFeatureHub.root to listOf(
                "automation", "সময়", "সময়", "ডেলিভারি ক্যালকুলেটর", "জোন", "প্রমোশন", "নোটিফিকেশন",
                "sales", "stock", "order intelligence", "customer", "profit", "expense",
                "quick action", "global search", "report", "invoice", "guide",
                "biometric", "security", "role", "activity", "sync", "offline",
                "backup", "restore", "inventory", "seo", "social", "history"
            ),
            binding.sectionStoreProfile to listOf("স্টোর", "প্রোফাইল", "নাম", "ফোন", "হটলাইন", "whatsapp", "মার্কি"),
            binding.sectionPaymentConfig to listOf("পেমেন্ট", "বিকাশ", "নগদ", "ক্যাশ", "payment"),
            binding.sectionDeliveryPricing to listOf("ডেলিভারি", "চার্জ", "ভ্যাট", "অর্ডার", "ফ্রি"),
            binding.sectionSystemControls to listOf("সিস্টেম", "মেইনটেনেন্স", "ওয়েলকাম", "maintenance"),
            binding.sectionStorePolicies to listOf("পলিসি", "about", "return", "privacy", "রিটার্ন")
        )
        binding.etSettingsSearch.doAfterTextChanged { editable ->
            val query = editable?.toString()?.trim()?.lowercase().orEmpty()
            sections.forEach { pair ->
                val section = pair.first
                val keywords = pair.second
                section.visibility = if (query.isBlank() || keywords.any { it.contains(query) }) View.VISIBLE else View.GONE
            }
        }
    }

    private fun setupLivePreview() {
        listOf(binding.etStoreName, binding.etMarquee, binding.etPhone, binding.etBkash, binding.etNagad).forEach { field ->
            field.doAfterTextChanged { updateLivePreview() }
        }
        listOf(binding.swBkashOn, binding.swNagadOn, binding.swCodOn).forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        }
    }

    private fun updateLivePreview() {
        val store = binding.etStoreName.text?.toString()?.trim().orEmpty().ifBlank { "আপনার স্টোরের নাম" }
        val notice = binding.etMarquee.text?.toString()?.trim().orEmpty().ifBlank { "স্টোরের নোটিশ এখানে দেখাবে" }
        val phone = binding.etPhone.text?.toString()?.trim().orEmpty().ifBlank { "নম্বর যোগ করা হয়নি" }
        val methods = mutableListOf<String>()
        if (binding.swBkashOn.isChecked) methods.add("বিকাশ")
        if (binding.swNagadOn.isChecked) methods.add("নগদ")
        if (binding.swCodOn.isChecked) methods.add("ক্যাশ অন ডেলিভারি")
        val paymentText = methods.joinToString(" • ").ifBlank { "কোনো পেমেন্ট পদ্ধতি চালু নেই" }
        binding.tvSettingsPreview.text = store + "\n" + notice + "\nযোগাযোগ: " + phone + "\nপেমেন্ট: " + paymentText
    }

    private fun setupDirtyTracking() {
        val fields = listOf(
            binding.etStoreName, binding.etMarquee, binding.etPhone, binding.etWa,
            binding.etBkash, binding.etNagad, binding.etDelIn, binding.etDelOut,
            binding.etTax, binding.etMinOrder, binding.etFreeDel, binding.etWelcomeMsg,
            binding.etPolAbout, binding.etPolReturn, binding.etPolPrivacy
        )
        fields.forEach { field ->
            field.doAfterTextChanged {
                if (!isPopulatingSettings) markSettingsDirty()
            }
        }
        listOf(binding.swBkashOn, binding.swNagadOn, binding.swCodOn, binding.swMaintenance, binding.swWelcomeEnabled).forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ ->
                if (!isPopulatingSettings) markSettingsDirty()
                updateLivePreview()
                updateHealthStatus()
            }
        }
    }

    private fun markSettingsDirty() {
        hasUnsavedChanges = true
        updateDirtyIndicator()
        updateHealthStatus()
        updateLivePreview()
    }

    private fun updateDirtyIndicator() {
        binding.tvSettingsDirty.text = if (hasUnsavedChanges) "● পরিবর্তন সেভ করা হয়নি" else "✓ সব পরিবর্তন সেভ করা আছে"
        binding.tvSettingsDirty.setTextColor(
            if (hasUnsavedChanges) android.graphics.Color.rgb(180, 105, 25)
            else android.graphics.Color.rgb(23, 125, 83)
        )
    }

    private fun validateSettings(): List<String> {
        val errors = mutableListOf<String>()
        val storeName = binding.etStoreName.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val bkash = binding.etBkash.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val nagad = binding.etNagad.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val deliveryIn = binding.etDelIn.text?.toString()?.toDoubleOrNull()
        val deliveryOut = binding.etDelOut.text?.toString()?.toDoubleOrNull()
        val tax = binding.etTax.text?.toString()?.toDoubleOrNull()
        val minimum = binding.etMinOrder.text?.toString()?.toDoubleOrNull()
        val freeDelivery = binding.etFreeDel.text?.toString()?.toDoubleOrNull()
        if (storeName.isBlank()) errors += "স্টোরের নাম লিখুন।"
        if (phone.isNotBlank() && !phone.matches(Regex("01[3-9][0-9]{8}"))) errors += "হটলাইন নম্বরটি ১১ সংখ্যার বৈধ বাংলাদেশি নম্বর হতে হবে।"
        if (binding.swBkashOn.isChecked && !bkash.matches(Regex("01[3-9][0-9]{8}"))) errors += "বিকাশ চালু রাখতে বৈধ ১১ সংখ্যার নম্বর দিন।"
        if (binding.swNagadOn.isChecked && !nagad.matches(Regex("01[3-9][0-9]{8}"))) errors += "নগদ চালু রাখতে বৈধ ১১ সংখ্যার নম্বর দিন।"
        if (deliveryIn == null || deliveryIn < 0) errors += "ঢাকার ভেতরের ডেলিভারি চার্জ সঠিকভাবে দিন।"
        if (deliveryOut == null || deliveryOut < 0) errors += "ঢাকার বাইরের ডেলিভারি চার্জ সঠিকভাবে দিন।"
        if (tax == null || tax !in 0.0..100.0) errors += "ভ্যাট ০ থেকে ১০০-এর মধ্যে হতে হবে।"
        if (minimum == null || minimum < 0) errors += "মিনিমাম অর্ডারের পরিমাণ সঠিকভাবে দিন।"
        if (freeDelivery == null || freeDelivery < 0) errors += "ফ্রি ডেলিভারি threshold সঠিকভাবে দিন।"
        return errors
    }

    private fun updateHealthStatus() {
        val issues = validateSettings()
        if (issues.isEmpty()) {
            binding.tvSettingsHealth.text = "✓ কনফিগারেশন ঠিক আছে · স্টোর সেটিংস প্রস্তুত"
            binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(23, 125, 83))
        } else {
            binding.tvSettingsHealth.text = "⚠ " + issues.size + "টি বিষয় যাচাই প্রয়োজন · " + issues.first()
            binding.tvSettingsHealth.setTextColor(android.graphics.Color.rgb(180, 105, 25))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
