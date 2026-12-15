package com.mmbazaar.admin.ui.sections

import android.content.res.ColorStateList
import android.graphics.Color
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.feature.shell.R as ShellR
import com.mmbazaar.admin.feature.shell.databinding.ItemSectionTileBinding
import com.mmbazaar.admin.ui.AdminSessionViewModel
import com.mmbazaar.admin.ui.AdminNavigator

data class SectionTile(
    val key: String,
    val icon: String,
    val name: String,
    val description: String,
    val category: String
)

class SectionsFragment : Fragment(ShellR.layout.fragment_sections) {
    private val viewModel: AdminSessionViewModel by activityViewModels()

    private val sections = listOf(
        SectionTile("refunds", "↩", "রিফান্ড", "ফেরত ও রিফান্ড রিকোয়েস্ট পরিচালনা", "কাস্টমার"),
        SectionTile("dropship", "🚚", "সাপ্লায়ার", "সাপ্লায়ার, পেমেন্ট ও পণ্য সিঙ্ক", "অপারেশন"),
        SectionTile("ownproducts", "▣", "নিজস্ব পণ্যের হিসাব", "স্টক, ক্রয়, বিক্রি ও লাভ-ক্ষতির হিসাব", "ক্যাটালগ"),
        SectionTile("bundles", "🎁", "বান্ডেল ও অফার", "প্যাকেজ, বান্ডেল ও হোম অফার", "ক্যাটালগ"),
        SectionTile("categories", "▤", "ক্যাটাগরি", "পণ্যের ক্যাটাগরি ও কালেকশন সাজান", "ক্যাটালগ"),
        SectionTile("banners", "▧", "ব্যানার", "হোমপেজের স্লাইডার ও প্রচার ব্যানার", "মার্কেটিং"),
        SectionTile("ads", "📣", "বিজ্ঞাপন", "হোম স্ক্রিনের বিজ্ঞাপন তৈরি ও পরিচালনা", "মার্কেটিং"),
        SectionTile("coupons", "％", "কুপন", "ডিসকাউন্ট কোড ও ব্যবহার সীমা", "মার্কেটিং"),
        SectionTile("users", "♙", "কাস্টমার", "রেজিস্টার্ড ও গেস্ট কাস্টমার", "কাস্টমার"),
        SectionTile("reviews", "★", "রিভিউ", "কাস্টমার রেটিং, মতামত ও উত্তর", "কাস্টমার"),
        SectionTile("chats", "☏", "লাইভ চ্যাট", "কাস্টমার ইনবক্স ও মেসেজ", "কাস্টমার"),
        SectionTile("toggles", "⚙", "ফিচার কন্ট্রোল", "ওয়েবসাইটের ফিচার চালু বা বন্ধ", "অপারেশন"),
        SectionTile("activity", "≡", "অ্যাক্টিভিটি লগ", "অ্যাডমিন কার্যক্রমের ইতিহাস", "অ্যাডমিন"),
        SectionTile("staff", "♧", "স্টাফ", "টিম, ভূমিকা ও অ্যাক্সেস পরিচালনা", "অ্যাডমিন")
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recycler = view.findViewById<RecyclerView>(ShellR.id.rvSections)
        val search = view.findViewById<EditText>(ShellR.id.etSectionSearch)
        val count = view.findViewById<TextView>(ShellR.id.tvSectionsCount)
        val empty = view.findViewById<TextView>(ShellR.id.tvSectionsEmpty)

        val categoryButtons = linkedMapOf(
            "সব" to view.findViewById<MaterialButton>(ShellR.id.btnFilterAll),
            "ক্যাটালগ" to view.findViewById<MaterialButton>(ShellR.id.btnFilterCatalog),
            "মার্কেটিং" to view.findViewById<MaterialButton>(ShellR.id.btnFilterMarketing),
            "কাস্টমার" to view.findViewById<MaterialButton>(ShellR.id.btnFilterCustomers),
            "অপারেশন" to view.findViewById<MaterialButton>(ShellR.id.btnFilterOperations),
            "অ্যাডমিন" to view.findViewById<MaterialButton>(ShellR.id.btnFilterAdmin)
        )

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
        recycler.setPadding(recycler.paddingLeft, recycler.paddingTop, recycler.paddingRight, dp(8))
        recycler.addItemDecoration(SectionGridSpacing(dp(9)))
        recycler.itemAnimator = androidx.recyclerview.widget.DefaultItemAnimator()
        recycler.adapter = adapter

        var activeCategory = "সব"
        var activeQuery = ""

        fun updateCategoryStyles() {
            categoryButtons.forEach { (category, button) ->
                val selected = category == activeCategory
                button.backgroundTintList = ColorStateList.valueOf(
                    if (selected) Color.rgb(20, 43, 74) else Color.WHITE
                )
                button.setTextColor(if (selected) Color.WHITE else Color.rgb(20, 43, 74))
                button.strokeColor = ColorStateList.valueOf(
                    if (selected) Color.rgb(20, 43, 74) else Color.rgb(210, 221, 232)
                )
            }
        }

        fun applyFilter() {
            val filtered = allowed.filter { tile ->
                val matchesCategory = activeCategory == "সব" || tile.category == activeCategory
                val matchesQuery = activeQuery.isBlank() ||
                    tile.name.contains(activeQuery, ignoreCase = true) ||
                    tile.description.contains(activeQuery, ignoreCase = true) ||
                    tile.key.contains(activeQuery, ignoreCase = true) ||
                    tile.category.contains(activeQuery, ignoreCase = true)
                matchesCategory && matchesQuery
            }
            adapter.submit(filtered)
            empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            recycler.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
            empty.text = if (activeQuery.isBlank() && activeCategory == "সব") {
                "আপনার অ্যাকাউন্টে কোনো সেকশন ব্যবহারযোগ্য নয়"
            } else {
                "এই ফিল্টারে কোনো সেকশন পাওয়া যায়নি"
            }
            count.text = if (activeCategory == "সব" && activeQuery.isBlank()) {
                "\${allowed.size} টি সেকশন"
            } else {
                "\${filtered.size} / \${allowed.size} টি সেকশন"
            }
        }

        categoryButtons.forEach { (category, button) ->
            button.setOnClickListener {
                activeCategory = category
                updateCategoryStyles()
                applyFilter()
            }
        }
        updateCategoryStyles()

        search.doAfterTextChanged {
            activeQuery = it?.toString()?.trim().orEmpty()
            applyFilter()
        }
        applyFilter()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun openSection(key: String) {
        (activity as? AdminNavigator)?.openSection(key)
    }
}

private class SectionAdapter(
    initialItems: List<SectionTile>,
    private val onClick: (SectionTile) -> Unit
) : RecyclerView.Adapter<SectionAdapter.ViewHolder>() {
    private var items = initialItems

    fun submit(rows: List<SectionTile>) {
        items = rows
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemSectionTileBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(
            ItemSectionTileBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvTileIcon.text = item.icon
            tvTileTitle.text = item.name
            tvTileDescription.text = item.description
            tvTileBadge.visibility = View.GONE
            root.setOnClickListener { onClick(item) }
        }
    }
}

private class SectionGridSpacing(private val spacing: Int) :
    RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val columns = (parent.layoutManager as? GridLayoutManager)?.spanCount ?: 1
        val column = position % columns
        outRect.left = spacing - column * spacing / columns
        outRect.right = (column + 1) * spacing / columns
        outRect.top = spacing
        outRect.bottom = spacing
    }
}
