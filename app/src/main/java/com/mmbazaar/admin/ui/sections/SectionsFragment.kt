package com.mmbazaar.admin.ui.sections

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.databinding.ItemSectionTileBinding
import com.mmbazaar.admin.ui.AdminViewModel
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment
import kotlinx.coroutines.launch

data class SectionTile(val key: String, val icon: String, val name: String, val badge: Int = 0)

class SectionsFragment : Fragment(R.layout.fragment_sections) {
    private val viewModel: AdminViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val rv = view.findViewById<RecyclerView>(R.id.rvSections)
        rv.layoutManager = GridLayoutManager(requireContext(), 2)

        val base = listOf(
            SectionTile("refunds", "🔄", "রিফান্ড"), SectionTile("dropship", "🚚", "সাপ্লায়ার"),
            SectionTile("ownproducts", "🏠", "নিজস্ব পণ্য"), SectionTile("bundles", "🎁", "বান্ডেল ও অফার"),
            SectionTile("categories", "📑", "ক্যাটাগরি"), SectionTile("banners", "🎨", "ব্যানার"),
            SectionTile("coupons", "🎟️", "কুপন"), SectionTile("users", "👥", "কাস্টমার"),
            SectionTile("reviews", "⭐", "রিভিউ"), SectionTile("toggles", "🎛️", "ফিচার"),
            SectionTile("activity", "📝", "লগ"), SectionTile("staff", "👔", "স্টাফ"),
            SectionTile("orders", "📦", "অর্ডার"), SectionTile("products", "🛍️", "পণ্য"),
            SectionTile("settings", "⚙️", "সেটিংস")
        )

        val allowed = base.filter { viewModel.isSectionAllowed(it.key) }
        rv.adapter = SectionAdapter(allowed) { openSection(it.key) }
    }

    private fun openSection(key: String) {
        val frag: Fragment = when (key) {
            "orders" -> OrdersFragment()
            "products" -> ProductsFragment.newInstance(false)
            "ownproducts" -> ProductsFragment.newInstance(true)
            "settings" -> SettingsFragment()
            "toggles" -> TogglesFragment()
            else -> ManagementListFragment.newInstance(key)
        }
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, frag)
            .addToBackStack(null)
            .commit()
    }
}

class SectionAdapter(private val items: List<SectionTile>, private val onClick: (SectionTile) -> Unit) :
    RecyclerView.Adapter<SectionAdapter.VH>() {
    inner class VH(val b: ItemSectionTileBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemSectionTileBinding.inflate(LayoutInflater.from(p.context), p, false))
    override fun getItemCount() = items.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.b.tvTileIcon.text = item.icon
        h.b.tvTileTitle.text = item.name
        h.b.tvTileBadge.visibility = if (item.badge > 0) View.VISIBLE else View.GONE
        h.b.tvTileBadge.text = item.badge.toString()
        h.b.root.setOnClickListener { onClick(item) }
    }
}
