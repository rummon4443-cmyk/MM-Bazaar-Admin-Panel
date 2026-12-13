package com.mmbazaar.admin.ui.sections

import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.ItemSectionTileBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment

data class SectionTile(
    val key: String,
    val icon: String,
    val name: String,
    val description: String
)

class SectionsFragment : Fragment(R.layout.fragment_sections) {
    private val viewModel: AdminViewModel by activityViewModels()

    private val sections = listOf(
        SectionTile("refunds", "↩", "রিফান্ড", "ফেরত ও রিফান্ড রিকোয়েস্ট"),
        SectionTile("dropship", "🚚", "সাপ্লায়ার", "সাপ্লায়ার, পেমেন্ট ও সিঙ্ক"),
        SectionTile("ownproducts", "▣", "নিজস্ব পণ্যের হিসাব", "স্টক, ক্রয়, বিক্রি ও লাভ-ক্ষতির হিসাব"),
        SectionTile("bundles", "🎁", "বান্ডেল ও অফার", "প্যাকেজ, বান্ডেল ও হোম অফার"),
        SectionTile("categories", "▤", "ক্যাটাগরি", "পণ্যের ক্যাটাগরি সাজান"),
        SectionTile("banners", "▧", "ব্যানার", "হোমপেজের স্লাইডার ব্যানার"),
        SectionTile("ads", "📣", "বিজ্ঞাপন", "হোম স্ক্রিনের বিজ্ঞাপন তৈরি ও পরিচালনা"),
        SectionTile("coupons", "％", "কুপন", "ডিসকাউন্ট কোড ও ব্যবহার সীমা"),
        SectionTile("users", "♙", "কাস্টমার", "রেজিস্টার্ড ও গেস্ট কাস্টমার"),
        SectionTile("reviews", "★", "রিভিউ", "কাস্টমার রেটিং ও উত্তর"),
        SectionTile("chats", "☏", "লাইভ চ্যাট", "কাস্টমার ইনবক্স ও মেসেজ"),
        SectionTile("toggles", "⚙", "ফিচার কন্ট্রোল", "ওয়েবসাইটের ফিচার চালু বা বন্ধ"),
        SectionTile("activity", "≡", "অ্যাক্টিভিটি লগ", "অ্যাডমিন কার্যক্রমের ইতিহাস"),
        SectionTile("staff", "♧", "স্টাফ", "টিম, ভূমিকা ও অ্যাক্সেস")
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recycler = view.findViewById<RecyclerView>(R.id.rvSections)
        val search = view.findViewById<EditText>(R.id.etSectionSearch)
        val count = view.findViewById<TextView>(R.id.tvSectionsCount)
        val empty = view.findViewById<TextView>(R.id.tvSectionsEmpty)

        val allowed = sections.filter { viewModel.isSectionAllowed(it.key) }
        val adapter = SectionAdapter(allowed) { openSection(it.key) }

        val screenWidthDp = resources.configuration.screenWidthDp
        val columnCount = when {
            screenWidthDp >= 900 -> 4
            screenWidthDp >= 600 -> 3
            else -> 2
        }
        recycler.layoutManager = GridLayoutManager(requireContext(), columnCount)
        recycler.setHasFixedSize(true)
        recycler.clipToPadding = false
        recycler.setPadding(
            recycler.paddingLeft,
            recycler.paddingTop,
            recycler.paddingRight,
            dp(8)
        )
        recycler.addItemDecoration(SectionGridSpacing(dp(8)))
        recycler.itemAnimator = androidx.recyclerview.widget.DefaultItemAnimator()
        recycler.adapter = adapter
        count.text = "${allowed.size} টি সেকশন"

        fun applyFilter(query: String) {
            val filtered = if (query.isBlank()) allowed else allowed.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true) ||
                    it.key.contains(query, ignoreCase = true)
            }
            adapter.submit(filtered)
            empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            recycler.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
            empty.text = if (query.isBlank()) "আপনার অ্যাকাউন্টে কোনো সেকশন ব্যবহারযোগ্য নয়" else "‘$query’ দিয়ে কোনো সেকশন পাওয়া যায়নি"
            count.text = if (query.isBlank()) "${allowed.size} টি সেকশন" else "${filtered.size} / ${allowed.size} টি সেকশন"
        }

        search.doAfterTextChanged { applyFilter(it?.toString()?.trim().orEmpty()) }
        applyFilter("")
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun openSection(key: String) {
        val fragment: Fragment = when (key) {
            "orders" -> OrdersFragment()
            "products" -> ProductsFragment.newInstance(false)
            "ownproducts" -> OwnInventoryFragment()
            "settings" -> SettingsFragment()
            "toggles" -> TogglesFragment()
            else -> ManagementListFragment.newInstance(key)
        }
        parentFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack("section-$key")
            .commit()
    }
}

private class SectionGridSpacing(private val spacing: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val columns = (parent.layoutManager as? GridLayoutManager)?.spanCount ?: 2
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val column = position % columns
        outRect.left = spacing - column * spacing / columns
        outRect.right = (column + 1) * spacing / columns
        outRect.top = spacing
        outRect.bottom = spacing
    }
}

class SectionAdapter(
    private var items: List<SectionTile>,
    private val onClick: (SectionTile) -> Unit
) : RecyclerView.Adapter<SectionAdapter.VH>() {

    inner class VH(val binding: ItemSectionTileBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(next: List<SectionTile>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = next.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                items[oldItemPosition].key == next[newItemPosition].key
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                items[oldItemPosition] == next[newItemPosition]
        })
        items = next
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSectionTileBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvTileIcon.text = item.icon
            tvTileTitle.text = item.name
            tvTileDescription.text = item.description
            tvTileBadge.visibility = View.GONE
            root.contentDescription = "${item.name}. ${item.description}"
            root.setOnClickListener { onClick(item) }
        }
    }
}
