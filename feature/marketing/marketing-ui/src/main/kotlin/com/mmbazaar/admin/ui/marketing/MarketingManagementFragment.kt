package com.mmbazaar.admin.ui.marketing

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import com.mmbazaar.admin.ui.AdminToast
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MarketingManagementFragment : Fragment(R.layout.fragment_list_with_fab) {
    private var _binding: FragmentListWithFabBinding? = null
    private val binding get() = _binding!!
    internal val marketingViewModel: MarketingViewModel by activityViewModels()
    private var query = ""
    private var job: Job? = null
    private var refreshing = false

    companion object {
        fun newInstance(key: String) = MarketingManagementFragment().apply {
            arguments = Bundle().apply { putString("KEY", key) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentListWithFabBinding.bind(view)

        val key = arguments?.getString("KEY") ?: return
        if (key !in setOf("banners", "ads", "coupons", "bundles")) {
            parentFragmentManager.popBackStack()
            return
        }

        val adapter = MarketingAdapter { count ->
            binding.tvSecCount.text = "$count টি"
            binding.tvSecEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
            binding.rvSecList.visibility = if (count == 0) View.GONE else View.VISIBLE
            binding.tvSecEmpty.text = if (query.isNotBlank()) {
                "কোনো ফলাফল পাওয়া যায়নি"
            } else {
                "এখনো কোনো তথ্য যোগ করা হয়নি"
            }
        }

        binding.rvSecList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSecList.setHasFixedSize(true)
        binding.rvSecList.adapter = adapter
        binding.btnSecBack.setOnClickListener { parentFragmentManager.popBackStack() }

        binding.tvSecHeader.text = mapOf(
            "banners" to "🎨 ব্যানার",
            "ads" to "📣 বিজ্ঞাপন",
            "coupons" to "🎟️ কুপন",
            "bundles" to "🎁 বান্ডেল ও হোম অফার"
        )[key].orEmpty()

        binding.tvSecDescription.text = mapOf(
            "banners" to "হোমপেজের স্লাইডার ব্যানার পরিচালনা করুন",
            "ads" to "হোম স্ক্রিনের বিজ্ঞাপন, ছবি, CTA, লিংক ও সক্রিয়তা নিয়ন্ত্রণ করুন",
            "coupons" to "ডিসকাউন্ট কোড, সীমা ও ব্যবহার পর্যবেক্ষণ করুন",
            "bundles" to "বান্ডেল তৈরি করুন এবং হোমপেজ অফার আপডেট করুন"
        )[key].orEmpty()

        binding.fabAdd.visibility = View.VISIBLE
        binding.fabAdd.text = if (key == "bundles") "＋ বান্ডেল / অফার" else "＋ নতুন যোগ করুন"
        binding.fabAdd.setOnClickListener {
            when (key) {
                "banners" -> showBannerDialog(null)
                "ads" -> showAdDialog(null)
                "coupons" -> showCouponDialog(null)
                "bundles" -> showBundleOrOfferDialog()
            }
        }

        binding.swipeRefreshList.setOnRefreshListener { refresh() }
        binding.btnSecRefresh.setOnClickListener { refresh() }
        binding.etSecSearch.doAfterTextChanged {
            query = it?.toString()?.trim()?.lowercase().orEmpty()
            render(key, adapter)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                marketingViewModel.toastEvent.collect { (message, isError) ->
                    AdminToast.show(binding.root, message, isError)
                }
            }
        }

        render(key, adapter)
        marketingViewModel.refresh()
    }

    private fun refresh() {
        if (refreshing) return
        refreshing = true
        _binding?.swipeRefreshList?.isRefreshing = true
        _binding?.btnSecRefresh?.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            marketingViewModel.refresh().join()
            val error = marketingViewModel.refreshError.value
            if (error == null) marketingViewModel.showMsg("তালিকা আপডেট হয়েছে")
            else marketingViewModel.showMsg(error, true)
            refreshing = false
            _binding?.swipeRefreshList?.isRefreshing = false
            _binding?.btnSecRefresh?.isEnabled = true
        }
    }

    private fun render(key: String, adapter: MarketingAdapter) {
        job?.cancel()
        job = viewLifecycleOwner.lifecycleScope.launch {
            when (key) {
                "banners" -> marketingViewModel.banners.collectLatest { rows ->
                    val items = rows.map { banner ->
                        MarketingRow(
                            title = banner.title.ifBlank { "ব্যানার" },
                            subtitle = "অর্ডার: ${banner.sort_order} • ${if (banner.is_active) "সক্রিয়" else "নিষ্ক্রিয়"}",
                            image = banner.image_url.takeUnless { it.startsWith("mmbazaar-banner://") },
                            badge = if (banner.image_url.startsWith("mmbazaar-banner://")) "BRAND" else null,
                            actions = listOf(
                                "এডিট" to { showBannerDialog(banner) },
                                "ডিলিট" to {
                                    confirmDestructive("ব্যানার ডিলিট", "এই ব্যানারটি মুছে ফেলবেন?") {
                                        marketingViewModel.runTask("ব্যানার ডিলিট হয়েছে") {
                                            marketingViewModel.deleteBanner(banner.id)
                                        }
                                    }
                                }
                            )
                        )
                    }
                    adapter.submit(filter(items))
                }

                "ads" -> marketingViewModel.ads.collectLatest { rows ->
                    val items = rows.map { ad ->
                        MarketingRow(
                            title = ad.title.ifBlank { "হোম বিজ্ঞাপন" },
                            subtitle = "${ad.subtitle}\n${if (ad.is_active) "সক্রিয়" else "নিষ্ক্রিয়"} • অর্ডার: ${ad.sort_order}",
                            image = ad.image_url,
                            badge = ad.badge_text,
                            actions = listOf(
                                "এডিট" to { showAdDialog(ad) },
                                "ডিলিট" to {
                                    confirmDestructive("বিজ্ঞাপন ডিলিট", "বিজ্ঞাপনটি মুছে ফেলবেন?") {
                                        marketingViewModel.runTask("বিজ্ঞাপন ডিলিট হয়েছে") {
                                            marketingViewModel.deleteAd(ad.id)
                                        }
                                    }
                                }
                            )
                        )
                    }
                    adapter.submit(filter(items))
                }

                "coupons" -> marketingViewModel.coupons.collectLatest { rows ->
                    val items = rows.map { coupon ->
                        MarketingRow(
                            title = coupon.code,
                            subtitle = "${if (coupon.type == "percent") "${coupon.value}%" else "৳${coupon.value}"} • ব্যবহার: ${coupon.used_count}/${coupon.usage_limit ?: "∞"}",
                            actions = listOf(
                                "এডিট" to { showCouponDialog(coupon) },
                                "ডিলিট" to {
                                    confirmDestructive("কুপন ডিলিট", "কুপনটি মুছে ফেলবেন?") {
                                        marketingViewModel.runTask("কুপন ডিলিট হয়েছে") {
                                            marketingViewModel.deleteCoupon(coupon.id)
                                        }
                                    }
                                }
                            )
                        )
                    }
                    adapter.submit(filter(items))
                }

                "bundles" -> marketingViewModel.bundles.collectLatest { rows ->
                    val items = rows.map { bundle ->
                        MarketingRow(
                            title = bundle.name,
                            subtitle = "৳${bundle.price.toInt()} • ${bundle.products.size} টি প্রোডাক্ট",
                            actions = listOf(
                                "এডিট" to { showBundleDialog(bundle) },
                                "ডিলিট" to {
                                    confirmDestructive("বান্ডেল ডিলিট", "বান্ডেলটি মুছে ফেলবেন?") {
                                        marketingViewModel.runTask("বান্ডেল ডিলিট হয়েছে") {
                                            marketingViewModel.deleteBundle(bundle.id)
                                        }
                                    }
                                }
                            )
                        )
                    }
                    adapter.submit(filter(items))
                }
            }
        }
    }

    private fun filter(rows: List<MarketingRow>): List<MarketingRow> {
        if (query.isBlank()) return rows
        return rows.filter { row ->
            row.title.contains(query, true) ||
                row.subtitle.contains(query, true) ||
                row.badge?.contains(query, true) == true
        }
    }

    internal fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        job?.cancel()
        _binding = null
        super.onDestroyView()
    }

    private data class MarketingRow(
        val title: String,
        val subtitle: String,
        val image: String? = null,
        val badge: String? = null,
        val actions: List<Pair<String, () -> Unit>> = emptyList()
    )

    private inner class MarketingAdapter(
        private val countChanged: (Int) -> Unit
    ) : RecyclerView.Adapter<MarketingAdapter.VH>() {
        private var rows = emptyList<MarketingRow>()

        fun submit(items: List<MarketingRow>) {
            rows = items
            notifyDataSetChanged()
            countChanged(items.size)
        }

        inner class VH(val binding: ItemSimpleRowBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val rowBinding = ItemSimpleRowBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return VH(rowBinding)
        }

        override fun getItemCount() = rows.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val row = rows[position]
            with(holder.binding) {
                tvRowTitle.text = row.title
                tvRowSubtitle.text = row.subtitle
                ivThumb.visibility = if (row.image == null) View.GONE else View.VISIBLE
                row.image?.let { ivThumb.load(it) }
                tvRowBadge.visibility = if (row.badge == null) View.GONE else View.VISIBLE
                tvRowBadge.text = row.badge
                llRowActions.removeAllViews()

                row.actions.forEach { (label, action) ->
                    val button = MaterialButton(
                        root.context,
                        null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle
                    ).apply {
                        text = label
                        isAllCaps = false
                        minWidth = 0
                        minHeight = dp(38)
                        insetTop = 0
                        insetBottom = 0
                        setOnClickListener { action() }
                    }
                    llRowActions.addView(button, LinearLayout.LayoutParams(-2, -2))
                }
            }
        }
    }
}
