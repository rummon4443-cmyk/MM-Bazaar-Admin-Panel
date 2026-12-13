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



internal fun ManagementListFragment.showCategoryDialog(c: Category?) {
        val box = formContainer()
        val name = supplierField(box, "ক্যাটাগরির নাম *", c?.name ?: "")
        val order = supplierField(
            box, "সাজানোর ক্রম", (c?.sort_order ?: 1).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "ক্যাটাগরি সক্রিয়"
            isChecked = c?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (c == null) "নতুন ক্যাটাগরি" else "ক্যাটাগরি এডিট").setView(formScroll(box)),
            validate = {
                when {
                    name.text.toString().trim().isBlank() -> "ক্যাটাগরির নাম লিখুন।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "সাজানোর ক্রম শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                viewModel.runTask("ক্যাটাগরি সেভ হয়েছে", "categories") {
                    catalogManagementViewModel.saveCategory(
                        c?.id,
                        name.text.toString().trim(),
                        order.text.toString().toIntOrNull() ?: 1,
                        active.isChecked
                    )
                }
            }
        )
    }

internal fun ManagementListFragment.showBannerDialog(b: Banner?) {
        val box = formContainer()
        val title = supplierField(box, "ব্যানারের শিরোনাম", b?.title ?: "")
        val templates = listOf(
            "MM BAZAAR Signature" to "mmbazaar-banner://signature",
            "New Collection" to "mmbazaar-banner://collection",
            "Special Deals" to "mmbazaar-banner://deals"
        )
        box.addView(TextView(requireContext()).apply {
            text = "ব্যানারের ডিজাইন"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val template = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                templates.map { it.first }
            ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            val selected = templates.indexOfFirst { it.second == b?.image_url }.coerceAtLeast(0)
            setSelection(selected)
        }
        box.addView(template, LinearLayout.LayoutParams(-1, dp(50)))
        box.addView(TextView(requireContext()).apply {
            text = "ছবি আপলোড লাগবে না। User App নিজেই MM BAZAAR-এর ব্র্যান্ড ডিজাইনে ব্যানার তৈরি করবে।"
            textSize = 11f
            setTextColor(android.graphics.Color.rgb(100, 116, 139))
            setPadding(dp(2), dp(4), dp(2), dp(8))
        })
        val link = supplierField(box, "গন্তব্য URL (ঐচ্ছিক)", b?.link_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val order = supplierField(
            box, "সাজানোর ক্রম", (b?.sort_order ?: 1).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "ব্যানার সক্রিয়"
            isChecked = b?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (b == null) "নতুন ব্র্যান্ড ব্যানার" else "ব্র্যান্ড ব্যানার এডিট").setView(formScroll(box)),
            validate = {
                val linkUrl = link.text.toString().trim()
                val scheme = runCatching { android.net.Uri.parse(linkUrl).scheme }.getOrNull()
                when {
                    linkUrl.isNotBlank() && scheme !in listOf("http", "https", "mmbazaar") -> "গন্তব্য URL http(s) অথবা mmbazaar হতে হবে।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "সাজানোর ক্রম শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("title", title.text.toString().trim())
                    put("image_url", templates[template.selectedItemPosition.coerceIn(templates.indices)].second)
                    put("link_url", link.text.toString().trim())
                    put("sort_order", order.text.toString().toIntOrNull() ?: 1)
                    put("is_active", active.isChecked)
                    if (b == null) put("created_at", AdminUtils.nowIso())
                }
                viewModel.runTask("ব্র্যান্ড ব্যানার সেভ হয়েছে", "banners") { marketingViewModel.saveBanner(b?.id, payload) }
            }
        )
    }

internal fun ManagementListFragment.showAdDialog(ad: AdCampaign?) {
        val box = formContainer()
        val title = supplierField(box, "বিজ্ঞাপনের শিরোনাম *", ad?.title ?: "")
        val subtitle = supplierField(box, "ছোট বিবরণ", ad?.subtitle ?: "")
        val badge = supplierField(box, "ব্যাজ / ক্যাম্পেইন লেবেল", ad?.badge_text ?: "FEATURED")
        val button = supplierField(box, "বাটনের লেখা", ad?.button_text ?: "এখনই দেখুন")
        val image = supplierField(box, "বিজ্ঞাপনের ছবির URL *", ad?.image_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val link = supplierField(box, "গন্তব্য লিংক (পণ্য / ওয়েবসাইট)", ad?.link_url ?: "", android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI)
        val order = supplierField(box, "প্রদর্শনের অগ্রাধিকার", (ad?.sort_order ?: 1).toString(), android.text.InputType.TYPE_CLASS_NUMBER)
        val active = CheckBox(requireContext()).apply {
            text = "বিজ্ঞাপন সক্রিয়"
            isChecked = ad?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (ad == null) "নতুন বিজ্ঞাপন" else "বিজ্ঞাপন সম্পাদনা").setView(formScroll(box)),
            validate = {
                val imageUrl = image.text.toString().trim()
                val linkUrl = link.text.toString().trim()
                val linkScheme = runCatching { android.net.Uri.parse(linkUrl).scheme }.getOrNull()
                when {
                    title.text.toString().trim().isBlank() -> "বিজ্ঞাপনের শিরোনাম লিখুন।"
                    imageUrl.isBlank() || !android.util.Patterns.WEB_URL.matcher(imageUrl).matches() -> "সঠিক ছবির URL দিন।"
                    linkUrl.isNotBlank() && linkScheme !in listOf("http", "https", "mmbazaar") -> "গন্তব্য লিংক http(s) অথবা mmbazaar হতে হবে।"
                    (order.text.toString().toIntOrNull() ?: -1) < 0 -> "অগ্রাধিকার শূন্য বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val payload = buildJsonObject {
                    put("title", title.text.toString().trim())
                    put("subtitle", subtitle.text.toString().trim())
                    put("badge_text", badge.text.toString().trim().ifBlank { "FEATURED" })
                    put("button_text", button.text.toString().trim().ifBlank { "এখনই দেখুন" })
                    put("image_url", image.text.toString().trim())
                    put("link_url", link.text.toString().trim())
                    put("sort_order", order.text.toString().toIntOrNull() ?: 1)
                    put("is_active", active.isChecked)
                    if (ad == null) put("created_at", AdminUtils.nowIso())
                }
                viewModel.runTask("বিজ্ঞাপন সেভ হয়েছে", "ads") { marketingViewModel.saveAd(ad?.id, payload) }
            }
        )
    }

internal fun ManagementListFragment.showCouponDialog(c: Coupon?) {
        val box = formContainer()
        val code = supplierField(box, "কুপন কোড *", c?.code ?: "")
        val type = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("percent", "flat"))
            if (c?.type == "flat") setSelection(1)
        }
        box.addView(TextView(requireContext()).apply {
            text = "ডিসকাউন্টের ধরন"
            textSize = 12f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.rgb(71, 85, 105))
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        box.addView(type, LinearLayout.LayoutParams(-1, dp(50)))
        val value = supplierField(
            box, "ডিসকাউন্টের পরিমাণ *", c?.value?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val minimum = supplierField(
            box, "মিনিমাম অর্ডার (৳)", (c?.min_order ?: 0.0).toString(),
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val maximum = supplierField(
            box, "সর্বোচ্চ ছাড় (ঐচ্ছিক)", c?.max_discount?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        val limit = supplierField(
            box, "ব্যবহার সীমা (ঐচ্ছিক)", c?.usage_limit?.toString() ?: "",
            android.text.InputType.TYPE_CLASS_NUMBER
        )
        val active = CheckBox(requireContext()).apply {
            text = "কুপন সক্রিয়"
            isChecked = c?.is_active ?: true
            setPadding(dp(2), dp(10), dp(2), dp(8))
        }
        box.addView(active)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle(if (c == null) "নতুন কুপন" else "কুপন এডিট").setView(formScroll(box)),
            validate = {
                val amount = value.text.toString().toDoubleOrNull()
                val minOrder = minimum.text.toString().toDoubleOrNull()
                val maxDiscount = maximum.text.toString().trim()
                val usageLimit = limit.text.toString().trim()
                when {
                    code.text.toString().trim().isBlank() -> "কুপন কোড লিখুন।"
                    amount == null || amount <= 0 -> "ডিসকাউন্টের পরিমাণ শূন্যের বেশি হতে হবে।"
                    type.selectedItem.toString() == "percent" && amount > 100 -> "শতকরা ছাড় ১০০-এর বেশি হতে পারে না।"
                    minOrder == null || minOrder < 0 -> "মিনিমাম অর্ডারের পরিমাণ সঠিক নয়।"
                    maxDiscount.isNotBlank() && (maxDiscount.toDoubleOrNull() == null || maxDiscount.toDouble() < 0) -> "সর্বোচ্চ ছাড়ের পরিমাণ সঠিক নয়।"
                    usageLimit.isNotBlank() && (usageLimit.toIntOrNull() == null || usageLimit.toInt() <= 0) -> "ব্যবহার সীমা ১ বা তার বেশি দিন।"
                    else -> null
                }
            },
            onSave = {
                val couponCode = code.text.toString().trim().uppercase()
                val payload = buildJsonObject {
                    put("code", couponCode)
                    put("type", type.selectedItem.toString())
                    put("value", value.text.toString().toDoubleOrNull() ?: 0.0)
                    put("min_order", minimum.text.toString().toDoubleOrNull() ?: 0.0)
                    maximum.text.toString().toDoubleOrNull()?.let { put("max_discount", it) } ?: put("max_discount", JsonNull)
                    limit.text.toString().toIntOrNull()?.let { put("usage_limit", it) } ?: put("usage_limit", JsonNull)
                    put("is_active", active.isChecked)
                    if (c == null) { put("used_count", 0); put("created_at", AdminUtils.nowIso()) }
                }
                viewModel.runTask("কুপন সেভ হয়েছে", "coupons") { marketingViewModel.saveCoupon(c?.id, couponCode, payload) }
            }
        )
    }

internal fun ManagementListFragment.showBundleOrOfferDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("বান্ডেল ও অফার")
            .setItems(arrayOf("🎁 নতুন বান্ডেল তৈরি", "🏠 হোমপেজের ৩টি অফার এডিট")) { _, index ->
                if (index == 0) showBundleDialog(null) else showHomeOffersDialog()
            }
            .setNegativeButton("বন্ধ", null)
            .show()
    }

internal fun ManagementListFragment.showBundleDialog(b: BundleOffer?) {
        val products = viewModel.products.value
        if (products.isEmpty()) {
            viewModel.showMsg("বান্ডেল তৈরির আগে পণ্য যোগ করুন।", true)
            return
        }
        val selected = BooleanArray(products.size) { b?.products?.contains(products[it].id) == true }
        AlertDialog.Builder(requireContext())
            .setTitle("বান্ডেলে পণ্য বাছাই")
            .setMultiChoiceItems(products.map { "${it.title} (৳${it.price.toInt()})" }.toTypedArray(), selected) { _, index, checked ->
                selected[index] = checked
            }
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরবর্তী") { _, _ ->
                val chosenIds = products.filterIndexed { index, _ -> selected[index] }.map { it.id }
                if (chosenIds.isEmpty()) {
                    viewModel.showMsg("কমপক্ষে একটি পণ্য বাছাই করুন।", true)
                    return@setPositiveButton
                }
                val box = formContainer()
                val name = supplierField(box, "বান্ডেলের নাম *", b?.name ?: "")
                val price = supplierField(
                    box, "বান্ডেল মূল্য (৳) *", b?.price?.toString() ?: "",
                    android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                )
                showValidatedForm(
                    AlertDialog.Builder(requireContext()).setTitle("বান্ডেলের তথ্য").setView(formScroll(box)),
                    validate = {
                        when {
                            name.text.toString().trim().isBlank() -> "বান্ডেলের নাম লিখুন।"
                            (price.text.toString().toDoubleOrNull() ?: 0.0) <= 0 -> "বান্ডেলের মূল্য শূন্যের বেশি দিন।"
                            else -> null
                        }
                    },
                    onSave = {
                        val payload = buildJsonObject {
                            put("name", name.text.toString().trim())
                            put("price", price.text.toString().toDoubleOrNull() ?: 0.0)
                            put("products", buildJsonArray { chosenIds.forEach { add(JsonPrimitive(it)) } })
                            put("is_active", true)
                            if (b == null) put("created_at", AdminUtils.nowIso())
                        }
                        viewModel.runTask("বান্ডেল সেভ হয়েছে", "bundles") { marketingViewModel.saveBundle(b?.id, payload) }
                    }
                )
            }
            .show()
    }

internal fun ManagementListFragment.showHomeOffersDialog() {
        val settings = viewModel.settings.value
        val box = formContainer()
        val offer1Title = supplierField(box, "অফার ১ শিরোনাম", settings.offer1_title)
        val offer1Subtitle = supplierField(box, "অফার ১ বিবরণ", settings.offer1_sub)
        val offer2Title = supplierField(box, "অফার ২ শিরোনাম", settings.offer2_title)
        val offer2Subtitle = supplierField(box, "অফার ২ বিবরণ", settings.offer2_sub)
        val offer3Title = supplierField(box, "অফার ৩ শিরোনাম", settings.offer3_title)
        val offer3Subtitle = supplierField(box, "অফার ৩ বিবরণ", settings.offer3_sub)
        showValidatedForm(
            AlertDialog.Builder(requireContext()).setTitle("হোমপেজের ৩টি অফার").setView(formScroll(box)),
            validate = {
                val hasPartialOffer = listOf(
                    offer1Title to offer1Subtitle,
                    offer2Title to offer2Subtitle,
                    offer3Title to offer3Subtitle
                ).any { (title, subtitle) ->
                    title.text.toString().isBlank() != subtitle.text.toString().isBlank()
                }
                if (hasPartialOffer) "প্রতিটি অফারের শিরোনাম ও বিবরণ দুটোই দিন, অথবা দুটোই খালি রাখুন।" else null
            },
            onSave = {
                val updated = settings.copy(
                    offer1_title = offer1Title.text.toString().trim(),
                    offer1_sub = offer1Subtitle.text.toString().trim(),
                    offer2_title = offer2Title.text.toString().trim(),
                    offer2_sub = offer2Subtitle.text.toString().trim(),
                    offer3_title = offer3Title.text.toString().trim(),
                    offer3_sub = offer3Subtitle.text.toString().trim()
                )
                viewModel.runTask("হোমপেজ অফার সেভ হয়েছে", "settings") { settingsViewModel.saveSettings(updated) }
            }
        )
    }
