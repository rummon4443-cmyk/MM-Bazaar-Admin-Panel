package com.mmbazaar.admin.ui.sections

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.feature.shell.R as ShellR
import com.mmbazaar.admin.feature.shell.databinding.ItemSectionTileBinding
import com.mmbazaar.admin.ui.AdminNavigator
import com.mmbazaar.admin.ui.AdminSessionViewModel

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
        SectionTile("refunds", "↩", "রিফান্ড", "রিফান্ড অনুরোধ ও ফেরত ব্যবস্থাপনা", "কাস্টমার"),
        SectionTile("dropship", "🚚", "সাপ্লায়ার", "সরবরাহকারী তালিকা ও ড্যাশবোর্ড", "অপারেশন"),
        SectionTile("ownproducts", "▣", "নিজস্ব পণ্যের হিসাব", "স্টক ও ক্রয় ট্র্যাকিং", "ক্যাটালগ"),
        SectionTile("bundles", "％", "বান্ডেল ও অফার", "কম্বো ডিল ও প্রমোশন", "ক্যাটালগ"),
        SectionTile("categories", "◇", "ক্যাটাগরি", "পণ্য শ্রেণিবিন্যাস", "ক্যাটালগ"),
        SectionTile("banners", "▱", "ব্যানার", "হোম ব্যানার", "মার্কেটিং"),
        SectionTile("ads", "⚑", "বিজ্ঞাপন", "প্রচারণা", "মার্কেটিং"),
        SectionTile("coupons", "％", "কুপন", "ডিসকাউন্ট কোড ও ব্যবহার সীমা", "মার্কেটিং"),
        SectionTile("users", "♙", "কাস্টমার", "গ্রাহক প্রোফাইল", "কাস্টমার"),
        SectionTile("reviews", "★", "রিভিউ", "রেটিং ও মন্তব্য", "কাস্টমার"),
        SectionTile("chats", "☏", "লাইভ চ্যাট", "গ্রাহক সহায়তা ও বার্তা", "কাস্টমার"),
        SectionTile("toggles", "◉", "ফিচার কন্ট্রোল", "মডিউল টগল ও মূল নিয়ন্ত্রণ", "অপারেশন"),
        SectionTile("activity", "◷", "অ্যাক্টিভিটি লগ", "সিস্টেম অডিট", "অ্যাডমিন"),
        SectionTile("staff", "♙", "স্টাফ", "কর্মী ও অনুমতি", "অ্যাডমিন")
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recycler = view.findViewById<RecyclerView>(ShellR.id.rvSections)
        val empty = view.findViewById<TextView>(ShellR.id.tvSectionsEmpty)
        val allowed = sections.filter { viewModel.isSectionAllowed(it.key) }
        val headerAdapter = SectionsHeaderAdapter()
        val tileAdapter = SectionAdapter(allowed) { openSection(it.key) }
        val screenWidthDp = resources.configuration.screenWidthDp
        val columnCount = when {
            screenWidthDp >= 900 -> 4
            screenWidthDp >= 600 -> 3
            else -> 2
        }
        val spanCount = columnCount * 3
        val gridLayoutManager = GridLayoutManager(requireContext(), spanCount).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    if (position == 0) return spanCount
                    val tilePosition = position - 1
                    val units = tileAdapter.spanUnits(tilePosition)
                    return (units * columnCount / 2).coerceIn(1, spanCount)
                }
            }
        }

        recycler.layoutManager = gridLayoutManager
        recycler.setHasFixedSize(false)
        recycler.clipToPadding = false
        recycler.addItemDecoration(SectionGridSpacing(dp(9)))
        recycler.itemAnimator = androidx.recyclerview.widget.DefaultItemAnimator()
        recycler.adapter = ConcatAdapter(headerAdapter, tileAdapter)

        val header = headerAdapter.headerView
        val search = header.findViewById<EditText>(ShellR.id.etSectionSearch)
        val count = header.findViewById<TextView>(ShellR.id.tvSectionsCount)
        val categoryButtons = linkedMapOf(
            "সব" to header.findViewById<MaterialButton>(ShellR.id.btnFilterAll),
            "ক্যাটালগ" to header.findViewById<MaterialButton>(ShellR.id.btnFilterCatalog),
            "মার্কেটিং" to header.findViewById<MaterialButton>(ShellR.id.btnFilterMarketing),
            "কাস্টমার" to header.findViewById<MaterialButton>(ShellR.id.btnFilterCustomers),
            "অপারেশন" to header.findViewById<MaterialButton>(ShellR.id.btnFilterOperations),
            "অ্যাডমিন" to header.findViewById<MaterialButton>(ShellR.id.btnFilterAdmin)
        )

        var activeCategory = "সব"
        var activeQuery = ""

        fun updateCategoryStyles() {
            categoryButtons.forEach { (category, button) ->
                val selected = category == activeCategory
                button.backgroundTintList = ColorStateList.valueOf(
                    if (selected) Color.rgb(37, 48, 42) else Color.WHITE
                )
                button.setTextColor(if (selected) Color.WHITE else Color.rgb(55, 61, 56))
                button.strokeColor = ColorStateList.valueOf(
                    if (selected) Color.rgb(37, 48, 42) else Color.rgb(218, 216, 208)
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
            tileAdapter.submit(filtered)
            empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            empty.text = if (activeQuery.isBlank() && activeCategory == "সব") {
                "আপনার অ্যাকাউন্টে কোনো সেকশন ব্যবহারযোগ্য নয়"
            } else {
                "এই ফিল্টারে কোনো সেকশন পাওয়া যায়নি"
            }
            count.text = if (activeCategory == "সব" && activeQuery.isBlank()) {
                "${allowed.size}টি মডিউল"
            } else {
                "${filtered.size} / ${allowed.size}টি মডিউল"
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

private class SectionsHeaderAdapter : RecyclerView.Adapter<SectionsHeaderAdapter.HeaderHolder>() {
    val headerView: View

    init {
        val context = androidx.appcompat.view.ContextThemeWrapper(
            androidx.appcompat.app.AppCompatActivity(), 0
        )
        headerView = LayoutInflater.from(context).inflate(ShellR.layout.item_sections_header, null, false)
    }

    inner class HeaderHolder(val view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HeaderHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(ShellR.layout.item_sections_header, parent, false)
        return HeaderHolder(view)
    }

    override fun onBindViewHolder(holder: HeaderHolder, position: Int) = Unit
    override fun getItemCount(): Int = 1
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

    fun spanUnits(position: Int): Int = spanUnitsFor(items.getOrNull(position)?.key)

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
        val wide = spanUnits(item.key) >= 4
        val palette = tilePalette(item.key)
        with(holder.binding) {
            tvTileIcon.text = item.icon
            tvTileTitle.text = item.name
            tvTileDescription.text = item.description
            tvTileBadge.visibility = View.GONE
            sectionTileCard.setCardBackgroundColor(palette.first)
            sectionTileCard.strokeColor = palette.second
            tileIconContainer.setBackgroundColor(palette.third)
            tvTileTitle.textSize = if (wide) 15f else 14f
            tvTileDescription.textSize = if (wide) 11f else 10.5f
            tileContent.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            tileContent.gravity = if (wide) android.view.Gravity.CENTER_VERTICAL else android.view.Gravity.TOP
            tileContent.setPadding(dp(root, 12), dp(root, 12), dp(root, 12), dp(root, 12))
            tileIconContainer.layoutParams = tileIconContainer.layoutParams.apply {
                width = dp(root, if (wide) 42 else 38)
                height = dp(root, if (wide) 42 else 38)
                if (wide) {
                    (this as LinearLayout.LayoutParams).marginEnd = dp(root, 12)
                    topMargin = 0
                } else {
                    (this as LinearLayout.LayoutParams).marginEnd = 0
                }
            }
            tileTextContainer.layoutParams = tileTextContainer.layoutParams.apply {
                width = if (wide) 0 else ViewGroup.LayoutParams.MATCH_PARENT
                if (wide) {
                    (this as LinearLayout.LayoutParams).weight = 1f
                    topMargin = 0
                } else {
                    (this as LinearLayout.LayoutParams).weight = 0f
                    topMargin = dp(root, 7)
                }
            }
            root.minimumHeight = dp(root, when {
                item.key == "toggles" -> 82
                wide -> 104
                else -> 132
            })
            root.setOnClickListener { onClick(item) }
        }
    }

    private fun dp(view: View, value: Int): Int =
        (value * view.resources.displayMetrics.density).toInt()
}

private fun spanUnitsFor(key: String?): Int = when (key) {
    "refunds", "toggles" -> 6
    "dropship", "bundles", "chats" -> 4
    "ownproducts", "categories", "reviews" -> 2
    "banners", "ads", "users" -> 2
    "activity", "staff" -> 3
    else -> 3
}

private fun tilePalette(key: String): Triple<Int, Int, Int> = when (key) {
    "refunds" -> Triple(Color.rgb(252, 232, 230), Color.rgb(230, 202, 199), Color.rgb(248, 207, 202))
    "dropship" -> Triple(Color.rgb(243, 237, 253), Color.rgb(216, 207, 232), Color.rgb(232, 221, 250))
    "ownproducts" -> Triple(Color.rgb(255, 244, 222), Color.rgb(232, 218, 188), Color.rgb(250, 231, 190))
    "bundles" -> Triple(Color.rgb(255, 239, 230), Color.rgb(232, 211, 198), Color.rgb(250, 222, 207))
    "categories", "chats" -> Triple(Color.rgb(232, 245, 239), Color.rgb(204, 222, 213), Color.rgb(215, 238, 227))
    "banners" -> Triple(Color.rgb(232, 242, 252), Color.rgb(205, 219, 232), Color.rgb(215, 234, 249))
    "ads", "reviews" -> Triple(Color.rgb(255, 247, 224), Color.rgb(232, 222, 190), Color.rgb(250, 237, 199))
    "users", "staff" -> Triple(Color.rgb(240, 238, 253), Color.rgb(215, 210, 233), Color.rgb(227, 222, 249))
    "toggles" -> Triple(Color.rgb(242, 243, 239), Color.rgb(216, 218, 211), Color.rgb(229, 231, 224))
    "activity" -> Triple(Color.rgb(245, 243, 239), Color.rgb(221, 218, 211), Color.rgb(233, 231, 224))
    else -> Triple(Color.rgb(241, 241, 241), Color.rgb(220, 220, 220), Color.rgb(230, 230, 230))
}

private fun dp(view: View, value: Int): Int =
    (value * view.resources.displayMetrics.density).toInt()

private class SectionGridSpacing(private val spacing: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position <= 0 || position == RecyclerView.NO_POSITION) return
        val params = view.layoutParams as? GridLayoutManager.LayoutParams ?: return
        outRect.left = spacing - params.spanIndex * spacing / (parent.layoutManager as GridLayoutManager).spanCount
        outRect.right = (params.spanIndex + params.spanSize) * spacing /
            (parent.layoutManager as GridLayoutManager).spanCount
        outRect.top = spacing
        outRect.bottom = spacing
    }
}