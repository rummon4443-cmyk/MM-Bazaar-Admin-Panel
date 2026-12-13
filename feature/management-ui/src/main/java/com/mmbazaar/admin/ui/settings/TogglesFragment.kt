package com.mmbazaar.admin.ui.settings

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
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

class TogglesFragment : Fragment(R.layout.fragment_toggles) {
    private var _binding: FragmentTogglesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private var isPopulating = false
    private var hasUnsavedChanges = false
    private var pendingToggles: FeatureToggles? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTogglesBinding.bind(view)
        binding.btnToggleBack.setOnClickListener { parentFragmentManager.popBackStack() }

        val switches = listOf(
            binding.swBrand, binding.swSize, binding.swColor, binding.swOldPrice,
            binding.swFlashSale, binding.swWishlist, binding.swHideOutStock,
            binding.swBanners, binding.swMarquee, binding.swGuest, binding.swWaCheckout
        )
        switches.forEach { toggle ->
            toggle.setOnCheckedChangeListener { _, _ ->
                if (!isPopulating) {
                    hasUnsavedChanges = true
                    updateToggleStatus()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            settingsViewModel.loadError.collect { message ->
                if (!message.isNullOrBlank()) viewModel.showMsg(message, true)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            settingsViewModel.toggles.collect { toggles ->
                isPopulating = true
                binding.swBrand.isChecked = toggles.f_p_brand
                binding.swSize.isChecked = toggles.f_p_size
                binding.swColor.isChecked = toggles.f_p_color
                binding.swOldPrice.isChecked = toggles.f_p_oldprice
                binding.swFlashSale.isChecked = toggles.f_s_flash_sale
                binding.swWishlist.isChecked = toggles.f_s_wishlist
                binding.swHideOutStock.isChecked = toggles.f_s_hide_out_stock
                binding.swBanners.isChecked = toggles.f_s_banners
                binding.swMarquee.isChecked = toggles.f_s_marquee_notice
                binding.swGuest.isChecked = toggles.f_s_guest_checkout
                binding.swWaCheckout.isChecked = toggles.f_s_wa_checkout
                isPopulating = false

                if (pendingToggles == toggles) {
                    pendingToggles = null
                    hasUnsavedChanges = false
                } else if (pendingToggles == null) {
                    hasUnsavedChanges = false
                }
                updateToggleStatus()
            }
        }

        binding.btnSaveToggles.setOnClickListener {
            val updated = FeatureToggles(
                binding.swBrand.isChecked,
                binding.swSize.isChecked,
                binding.swColor.isChecked,
                binding.swOldPrice.isChecked,
                binding.swFlashSale.isChecked,
                binding.swWishlist.isChecked,
                binding.swHideOutStock.isChecked,
                binding.swBanners.isChecked,
                binding.swMarquee.isChecked,
                binding.swGuest.isChecked,
                binding.swWaCheckout.isChecked
            )
            if (!hasUnsavedChanges) {
                viewModel.showMsg("কোনো নতুন পরিবর্তন নেই", false)
                return@setOnClickListener
            }
            pendingToggles = updated
            binding.btnSaveToggles.isEnabled = false
            val task = viewModel.runTask("ফিচার কন্ট্রোল সেভ হয়েছে", "settings") {
                settingsViewModel.saveToggles(updated)
            }
            task.invokeOnCompletion {
                activity?.runOnUiThread {
                    _binding?.btnSaveToggles?.isEnabled = true
                    _binding?.let { updateToggleStatus() }
                }
            }
        }
        updateToggleStatus()
        settingsViewModel.refresh()
    }

    private fun updateToggleStatus() {
        _binding?.let { current ->
            current.tvToggleStatus.text = if (hasUnsavedChanges) {
                "● পরিবর্তন সেভ করা হয়নি"
            } else {
                "✓ সব ফিচার সেটিংস আপডেটেড"
            }
            current.tvToggleStatus.setTextColor(
                if (hasUnsavedChanges) android.graphics.Color.rgb(180, 105, 25)
                else android.graphics.Color.rgb(23, 125, 83)
            )
            current.btnSaveToggles.isEnabled = hasUnsavedChanges
        }
    }

    override fun onDestroyView() {
        pendingToggles = null
        hasUnsavedChanges = false
        isPopulating = false
        super.onDestroyView()
        _binding = null
    }
}
