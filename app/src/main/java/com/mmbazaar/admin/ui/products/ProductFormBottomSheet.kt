package com.mmbazaar.admin.ui.products

import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.databinding.DialogProductFormBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Locale

class ProductFormBottomSheet : BottomSheetDialogFragment() {

    private var _binding: DialogProductFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val variantInputs = mutableMapOf<String, EditText>()
    private var uploadingGallery = false
    private var editingProduct: Product? = null

    companion object {
        fun newInstance(productId: String? = null, ownOnly: Boolean = false) = ProductFormBottomSheet().apply {
            arguments = Bundle().apply {
                if (productId != null) putString("PID", productId)
                putBoolean("OWN", ownOnly)
            }
        }
    }

    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        viewModel.showMsg("ছবি ImgBB-তে আপলোড হচ্ছে...")
        lifecycleScope.launch {
            val bmp = requireContext().contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (bmp == null) { viewModel.showMsg("ছবি পড়া যায়নি", true); return@launch }
            viewModel.repo.uploadImageToImgBB(bmp)
                .onSuccess { url ->
                    if (uploadingGallery) {
                        val cur = binding.etGalleryUrls.text?.toString()?.trim().orEmpty()
                        binding.etGalleryUrls.setText(if (cur.isEmpty()) url else "$cur,$url")
                    } else binding.etImageUrl.setText(url)
                    viewModel.showMsg("ছবি আপলোড সফল")
                }
                .onFailure { viewModel.showMsg("ব্যর্থ: ${it.message}", true) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogProductFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pid = arguments?.getString("PID")
        editingProduct = if (pid != null) viewModel.products.value.find { it.id == pid } else null
        val defaultOwn = arguments?.getBoolean("OWN") ?: false
        val cats = viewModel.categories.value
        val sups = viewModel.suppliers.value

        binding.spCategory.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, cats.map { it.name })
        binding.spSupplier.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("-- নিজস্ব --") + sups.map { it.name })

        editingProduct?.let { p ->
            binding.tvProdFormTitle.text = "🔄 প্রোডাক্ট আপডেট"
            binding.etTitle.setText(p.title); binding.etBrand.setText(p.brand); binding.etDesc.setText(p.description)
            binding.etPrice.setText(p.price.toString()); binding.etOldPrice.setText(p.old_price?.toString() ?: "")
            binding.etPurchasePrice.setText(p.purchase_price.toString()); binding.etStock.setText(p.stock.toString())
            binding.etSizes.setText(p.sizes.joinToString(",")); binding.etColors.setText(p.colors.joinToString(","))
            binding.swFlashSale.isChecked = p.is_flash_sale
            binding.etFlashEndsAt.setText(p.flash_ends_at?.take(16)?.replace("T", " ") ?: "")
            binding.etImageUrl.setText(p.image_url)
            binding.etGalleryUrls.setText(p.image_gallery.joinToString(","))
            cats.indexOfFirst { it.id == p.category_id }.takeIf { it >= 0 }?.let { binding.spCategory.setSelection(it) }
            sups.indexOfFirst { it.id == p.supplier_id }.takeIf { it >= 0 }?.let { binding.spSupplier.setSelection(it + 1) }
            buildVariants(p.variant_stock ?: emptyMap())
        } ?: run { if (defaultOwn) binding.spSupplier.setSelection(0) }

        binding.btnBuildVariants.setOnClickListener { buildVariants(editingProduct?.variant_stock ?: emptyMap()) }
        binding.btnUploadMainImg.setOnClickListener { uploadingGallery = false; imagePicker.launch("image/*") }
        binding.btnUploadGalleryImg.setOnClickListener { uploadingGallery = true; imagePicker.launch("image/*") }
        binding.btnCancelProduct.setOnClickListener { dismiss() }

        binding.btnSaveProduct.setOnClickListener {
            val title = binding.etTitle.text?.toString()?.trim().orEmpty()
            val price = binding.etPrice.text?.toString()?.toDoubleOrNull()
            if (title.isEmpty() || price == null || price < 0) {
                viewModel.showMsg("সঠিক নাম ও মূল্য দিন", true); return@setOnClickListener
            }

            val supPos = binding.spSupplier.selectedItemPosition
            val selectedSup = if (supPos > 0) (sups.getOrNull(supPos - 1)?.id ?: "own") else "own"
            val oldPrice = binding.etOldPrice.text?.toString()?.toDoubleOrNull()
            val sizes = binding.etSizes.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val colors = binding.etColors.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val gallery = binding.etGalleryUrls.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val vStock = variantInputs.mapNotNull { (k, et) -> et.text?.toString()?.toIntOrNull()?.let { k to it } }.toMap()
            val flashRaw = binding.etFlashEndsAt.text?.toString()?.trim().orEmpty()
            val flashIso = parseFlashIso(flashRaw)

            val payload = buildJsonObject {
                put("title", title)
                put("brand", binding.etBrand.text?.toString()?.trim().orEmpty())
                put("description", binding.etDesc.text?.toString()?.trim().orEmpty())
                put("price", price)
                if (oldPrice != null) put("old_price", oldPrice) else put("old_price", JsonNull)
                put("purchase_price", binding.etPurchasePrice.text?.toString()?.toDoubleOrNull() ?: 0.0)
                put("stock", binding.etStock.text?.toString()?.toIntOrNull() ?: 0)
                put("category_id", cats.getOrNull(binding.spCategory.selectedItemPosition)?.id ?: "")
                put("supplier_id", selectedSup)
                put("sizes", buildJsonArray { sizes.forEach { add(JsonPrimitive(it)) } })
                put("colors", buildJsonArray { colors.forEach { add(JsonPrimitive(it)) } })
                put("image_gallery", buildJsonArray { gallery.forEach { add(JsonPrimitive(it)) } })
                if (vStock.isNotEmpty()) put("variant_stock", buildJsonObject { vStock.forEach { (k, v) -> put(k, v) } }) else put("variant_stock", JsonNull)
                put("is_flash_sale", binding.swFlashSale.isChecked)
                if (flashIso != null) put("flash_ends_at", flashIso) else put("flash_ends_at", JsonNull)
                put("image_url", binding.etImageUrl.text?.toString()?.trim().orEmpty().ifEmpty { "https://via.placeholder.com/300" })
                put("is_active", true)
                if (editingProduct == null) put("created_at", AdminUtils.nowIso())
            }

            viewModel.runTask("প্রোডাক্ট সেভ হয়েছে", "products") {
                viewModel.repo.saveProduct(editingProduct?.id, payload)
            }
            dismiss()
        }
    }

    private fun parseFlashIso(raw: String): String? {
        if (raw.isEmpty()) return null
        return runCatching {
            val clean = raw.replace("T", " ").take(16)
            val d = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(clean) ?: return null
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(d)
        }.getOrNull()
    }

    private fun buildVariants(existing: Map<String, Int>) {
        binding.llVariantGrid.removeAllViews(); variantInputs.clear()
        val sizes = binding.etSizes.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val colors = binding.etColors.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val combos = mutableListOf<String>()
        if (sizes.isNotEmpty() && colors.isNotEmpty()) sizes.forEach { s -> colors.forEach { c -> combos.add("$s|$c") } }
        else if (sizes.isNotEmpty()) sizes.forEach { combos.add("$it|") }
        else if (colors.isNotEmpty()) combos.forEach { combos.add("|$it") }
        combos.forEach { key ->
            val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            val lbl = TextView(requireContext()).apply {
                text = key.replace("|", " / ").trim(' ', '/')
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val et = EditText(requireContext()).apply {
                hint = "স্টক"; inputType = InputType.TYPE_CLASS_NUMBER
                setText(existing[key]?.toString() ?: "")
                layoutParams = LinearLayout.LayoutParams(220, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            variantInputs[key] = et; row.addView(lbl); row.addView(et)
            binding.llVariantGrid.addView(row)
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
