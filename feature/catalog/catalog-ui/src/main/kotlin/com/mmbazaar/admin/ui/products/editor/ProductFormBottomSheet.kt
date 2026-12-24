package com.mmbazaar.admin.ui.products

import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.mmbazaar.admin.presentation.R as CoreR
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.feature.catalog.databinding.DialogProductFormBinding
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
    private val editorViewModel: ProductEditorViewModel by viewModels()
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
        val hostContext = this@ProductFormBottomSheet.context ?: return@registerForActivityResult
        val currentBinding = _binding ?: return@registerForActivityResult

        showMessage("ছবি Supabase Storage-এ আপলোড হচ্ছে...")
        currentBinding.btnUploadMainImg.isEnabled = false
        currentBinding.btnUploadGalleryImg.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val result = runCatching {
                val bitmap = hostContext.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: throw IllegalStateException("ছবি পড়া যায়নি")
                try {
                    editorViewModel.uploadImage(bitmap).getOrThrow()
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }

            result.onSuccess { url ->
                _binding?.let { activeBinding ->
                    if (uploadingGallery) {
                        val current = activeBinding.etGalleryUrls.text?.toString()?.trim().orEmpty()
                        activeBinding.etGalleryUrls.setText(if (current.isEmpty()) url else "$current,$url")
                    } else {
                        activeBinding.etImageUrl.setText(url)
                    }
                }
                showMessage("ছবি আপলোড সফল")
            }.onFailure {
                showMessage("ছবি আপলোড ব্যর্থ: ${it.message}", true)
            }

            _binding?.let { activeBinding ->
                activeBinding.btnUploadMainImg.isEnabled = true
                activeBinding.btnUploadGalleryImg.isEnabled = true
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = DialogProductFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }
        val sheetDialog = dialog as? BottomSheetDialog ?: return
        sheetDialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            isDraggable = false
            peekHeight = resources.displayMetrics.heightPixels
        }
        sheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
            sheet.setBackgroundColor(android.graphics.Color.WHITE)
            sheet.layoutParams = sheet.layoutParams.apply {
                width = ViewGroup.LayoutParams.MATCH_PARENT
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
            sheet.requestLayout()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { editorViewModel.refresh() }.onFailure { showMessage("প্রোডাক্টের তথ্য লোড হয়নি: ${it.message}", true) }
            val pid = arguments?.getString("PID")
        editingProduct = if (pid != null) editorViewModel.products.find { it.id == pid } else null
        val defaultOwn = arguments?.getBoolean("OWN") ?: false
        val cats = editorViewModel.categories
        val sups = editorViewModel.suppliers

        binding.spCategory.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            cats.map { it.name }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        binding.spCategory.dropDownVerticalOffset = dp(4)
        binding.spSupplier.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            listOf("-- নিজস্ব --") + sups.map { it.name }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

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

        binding.btnBuildVariants.setOnClickListener {
            val hasOptions = binding.etSizes.text?.isNotBlank() == true ||
                binding.etColors.text?.isNotBlank() == true
            if (!hasOptions) {
                showMessage("ভ্যারিয়েন্ট তৈরির আগে সাইজ বা কালার যোগ করুন।", true)
            } else {
                buildVariants(editingProduct?.variant_stock ?: emptyMap())
            }
        }
        binding.btnUploadMainImg.setOnClickListener { uploadingGallery = false; imagePicker.launch("image/*") }
        binding.btnUploadGalleryImg.setOnClickListener { uploadingGallery = true; imagePicker.launch("image/*") }
        binding.btnCancelProduct.setOnClickListener { dismiss() }

        binding.btnSaveProduct.setOnClickListener {
            val title = binding.etTitle.text?.toString()?.trim().orEmpty()
            val price = binding.etPrice.text?.toString()?.toDoubleOrNull()
            val oldPriceRaw = binding.etOldPrice.text?.toString()?.trim().orEmpty()
            val oldPrice = oldPriceRaw.toDoubleOrNull()
            val purchaseRaw = binding.etPurchasePrice.text?.toString()?.trim().orEmpty()
            val purchasePrice = if (purchaseRaw.isBlank()) 0.0 else purchaseRaw.toDoubleOrNull()
            val stock = binding.etStock.text?.toString()?.toIntOrNull()
            val mainImage = binding.etImageUrl.text?.toString()?.trim().orEmpty()
            val sizes = binding.etSizes.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val colors = binding.etColors.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val gallery = binding.etGalleryUrls.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val flashRaw = binding.etFlashEndsAt.text?.toString()?.trim().orEmpty()
            val flashIso = parseFlashIso(flashRaw)

            val invalidVariant = variantInputs.any { (_, field) ->
                val raw = field.text?.toString()?.trim().orEmpty()
                raw.isNotEmpty() && (raw.toIntOrNull() == null || raw.toInt() < 0)
            }
            val invalidGalleryUrl = gallery.any { !android.util.Patterns.WEB_URL.matcher(it).matches() }

            val validationError = when {
                title.isBlank() -> "প্রোডাক্টের নাম লিখুন।"
                price == null || price < 0 -> "সঠিক বিক্রয় মূল্য দিন।"
                oldPriceRaw.isNotBlank() && (oldPrice == null || oldPrice < 0) -> "কাটা দামের মান সঠিক নয়।"
                purchasePrice == null || purchasePrice < 0 -> "ক্রয়মূল্য শূন্য বা তার বেশি দিন।"
                stock == null || stock < 0 -> "স্টক শূন্য বা তার বেশি পূর্ণসংখ্যা হতে হবে।"
                cats.isEmpty() -> "প্রোডাক্ট সেভ করার আগে একটি ক্যাটাগরি তৈরি করুন।"
                cats.getOrNull(binding.spCategory.selectedItemPosition) == null -> "একটি ক্যাটাগরি নির্বাচন করুন।"
                mainImage.isNotBlank() && !android.util.Patterns.WEB_URL.matcher(mainImage).matches() -> "মেইন ছবির URL সঠিক নয়।"
                invalidGalleryUrl -> "গ্যালারির প্রতিটি ছবির URL সঠিকভাবে দিন।"
                flashRaw.isNotBlank() && flashIso == null -> "ফ্ল্যাশ সেলের সময় YYYY-MM-DD HH:MM ফরম্যাটে দিন।"
                invalidVariant -> "ভ্যারিয়েন্ট স্টক শূন্য বা তার বেশি পূর্ণসংখ্যা দিন।"
                else -> null
            }
            if (validationError != null) {
                showMessage(validationError, true)
                return@setOnClickListener
            }

            val supPos = binding.spSupplier.selectedItemPosition
            val selectedSup = if (supPos > 0) (sups.getOrNull(supPos - 1)?.id ?: "own") else "own"
            val vStock = variantInputs.mapNotNull { (key, field) ->
                field.text?.toString()?.trim().orEmpty().ifEmpty { "0" }.toIntOrNull()?.let { key to it }
            }.toMap()

            val payload = buildJsonObject {
                put("title", title)
                put("brand", binding.etBrand.text?.toString()?.trim().orEmpty())
                put("description", binding.etDesc.text?.toString()?.trim().orEmpty())
                put("price", price ?: 0.0)
                if (oldPrice != null) put("old_price", oldPrice) else put("old_price", JsonNull)
                put("purchase_price", purchasePrice ?: 0.0)
                put("stock", stock ?: 0)
                put("category_id", cats.getOrNull(binding.spCategory.selectedItemPosition)?.id ?: "")
                put("supplier_id", selectedSup)
                put("sizes", buildJsonArray { sizes.forEach { add(JsonPrimitive(it)) } })
                put("colors", buildJsonArray { colors.forEach { add(JsonPrimitive(it)) } })
                put("image_gallery", buildJsonArray { gallery.forEach { add(JsonPrimitive(it)) } })
                if (vStock.isNotEmpty()) put("variant_stock", buildJsonObject { vStock.forEach { (key, value) -> put(key, value) } }) else put("variant_stock", JsonNull)
                put("is_flash_sale", binding.swFlashSale.isChecked)
                if (flashIso != null) put("flash_ends_at", flashIso) else put("flash_ends_at", JsonNull)
                put("image_url", mainImage.ifEmpty { "https://via.placeholder.com/300" })
                put("is_active", true)
                if (editingProduct == null) put("created_at", AdminUtils.nowIso())
            }

            binding.btnSaveProduct.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { editorViewModel.saveProduct(editingProduct?.id, payload) }
                    .onSuccess {
                        showMessage("প্রোডাক্ট সেভ হয়েছে")
                        dismiss()
                    }
                    .onFailure {
                        binding.btnSaveProduct.isEnabled = true
                        showMessage("প্রোডাক্ট সেভ হয়নি: ${it.message}", true)
                    }
            }
        }
    
        }}


    private fun showMessage(message: String, isError: Boolean = false) {
        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
    }
    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun parseFlashIso(raw: String): String? {
        if (raw.isEmpty()) return null
        return runCatching {
            val clean = raw.replace("T", " ").take(16)
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
                isLenient = false
            }
            val date = parser.parse(clean) ?: return null
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(date)
        }.getOrNull()
    }

    private fun buildVariants(existing: Map<String, Int>) {
        binding.llVariantGrid.removeAllViews(); variantInputs.clear()
        val sizes = binding.etSizes.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val colors = binding.etColors.text?.toString().orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val combos = mutableListOf<String>()
        if (sizes.isNotEmpty() && colors.isNotEmpty()) sizes.forEach { s -> colors.forEach { c -> combos.add("$s|$c") } }
        else if (sizes.isNotEmpty()) sizes.forEach { combos.add("$it|") }
        else if (colors.isNotEmpty()) colors.forEach { combos.add("|$it") }
        combos.forEach { key ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
            val lbl = TextView(requireContext()).apply {
                text = key.replace("|", " / ").trim(' ', '/')
                textSize = 13f
                setTextColor(android.graphics.Color.rgb(49, 68, 92))
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, dp(54), 0.58f)
            }
            val et = EditText(requireContext()).apply {
                hint = "স্টক"
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(existing[key]?.toString() ?: "0")
                minHeight = dp(54)
                textSize = 14f
                setTextColor(android.graphics.Color.rgb(31, 41, 55))
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = androidx.core.content.ContextCompat.getDrawable(requireContext(), CoreR.drawable.bg_login_field)
                layoutParams = LinearLayout.LayoutParams(0, dp(54), 0.42f)
            }
            variantInputs[key] = et; row.addView(lbl); row.addView(et)
            binding.llVariantGrid.addView(row)
        }
    }

    override fun onDestroyView() {
        variantInputs.clear()
        super.onDestroyView()
        _binding = null
    }
}
