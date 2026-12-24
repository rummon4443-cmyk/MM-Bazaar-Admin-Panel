package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.data.model.Product
import kotlinx.coroutines.launch

/** Standalone stock-control screen. Product listing no longer performs stock mutations. */
class ProductStockFragment : Fragment() {
    private val vm: CatalogViewModel by activityViewModels()
    private var adapter: StockAdapter? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val c = requireContext()
        val root = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(245,247,251)) }
        val header = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18),dp(18),dp(18),dp(12)); setBackgroundColor(Color.WHITE) }
        header.addView(TextView(c).apply { text = "স্টক ম্যানেজমেন্ট"; textSize = 21f; setTypeface(typeface,Typeface.BOLD); setTextColor(Color.rgb(25,42,65)) })
        header.addView(TextView(c).apply { text = "প্রতিটি পণ্যের মজুত আলাদাভাবে বাড়ান বা কমান"; textSize = 12f; setTextColor(Color.rgb(105,119,137)); setPadding(0,dp(4),0,0) })
        root.addView(header)
        val list = RecyclerView(c).apply { layoutManager = LinearLayoutManager(c); setPadding(dp(12),dp(10),dp(12),dp(18)); clipToPadding = false }
        adapter = StockAdapter { product, delta ->
            if (delta < 0 && product.stock <= 0) {
                vm.showMsg("স্টক শূন্যের নিচে নামানো যাবে না", true)
            } else {
                vm.runTask("স্টক আপডেট হয়েছে", "products") {
                    vm.adjustSimpleStock(product.id, product.stock, delta)
                }
            }
        }
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(-1,0,1f))
        return root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view,state)
        viewLifecycleOwner.lifecycleScope.launch { vm.refreshCatalogTable("products").join() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.products.collect { adapter?.submit(it) }
            }
        }
    }

    private fun dp(v:Int) = (v*resources.displayMetrics.density).toInt()

    private inner class StockAdapter(private val onChange:(Product,Int)->Unit) : RecyclerView.Adapter<StockAdapter.Holder>() {
        private var items:List<Product> = emptyList()
        fun submit(value:List<Product>) { items=value; notifyDataSetChanged() }
        inner class Holder(val row:LinearLayout):RecyclerView.ViewHolder(row)
        override fun onCreateViewHolder(parent:ViewGroup,viewType:Int):Holder {
            val row=LinearLayout(parent.context).apply {
                orientation=LinearLayout.VERTICAL
                setPadding(dp(14),dp(12),dp(14),dp(12))
                background=GradientDrawable().apply { setColor(Color.WHITE); cornerRadius=dp(14).toFloat(); setStroke(dp(1),Color.rgb(226,232,240)) }
            }
            return Holder(row)
        }
        override fun onBindViewHolder(holder:Holder,position:Int) {
            val product=items[position]
            holder.row.removeAllViews()
            holder.row.addView(TextView(requireContext()).apply {
                text=product.title; textSize=14f; setTypeface(typeface,Typeface.BOLD); setTextColor(Color.rgb(31,45,64))
            })
            val stockColor=when { product.stock<=0 -> Color.rgb(180,35,58); product.stock<=10 -> Color.rgb(174,111,20); else -> Color.rgb(19,122,85) }
            val controls=LinearLayout(requireContext()).apply { gravity=Gravity.CENTER_VERTICAL; orientation=LinearLayout.HORIZONTAL; setPadding(0,dp(8),0,0) }
            controls.addView(TextView(requireContext()).apply {
                text="মজুত: ${product.stock}"; textSize=14f; setTypeface(typeface,Typeface.BOLD); setTextColor(stockColor)
            },LinearLayout.LayoutParams(0,dp(44),1f))
            val minus=MaterialButton(requireContext()).apply { text="−"; minWidth=dp(44); setOnClickListener { onChange(product,-1) } }
            val plus=MaterialButton(requireContext()).apply { text="+"; minWidth=dp(44); setOnClickListener { onChange(product,1) } }
            controls.addView(minus,LinearLayout.LayoutParams(dp(52),dp(44)).apply { marginEnd=dp(6) })
            controls.addView(plus,LinearLayout.LayoutParams(dp(52),dp(44)))
            holder.row.addView(controls)
        }
        override fun getItemCount()=items.size
    }
}
