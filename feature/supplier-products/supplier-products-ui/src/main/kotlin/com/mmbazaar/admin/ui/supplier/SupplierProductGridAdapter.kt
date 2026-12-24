package com.mmbazaar.admin.ui.supplierproducts

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.domain.supplierproducts.Product

/** Supplier-only grid. It accepts only supplier-domain products and exposes one action callback. */
class SupplierProductGridAdapter(private val onActions: (Product) -> Unit) :
    RecyclerView.Adapter<SupplierProductGridAdapter.Holder>() {
    private var rows: List<Product> = emptyList()
    fun submit(items: List<Product>) { rows = items.toList(); notifyDataSetChanged() }

    class Holder(val card: LinearLayout, val title: TextView, val details: TextView, val action: TextView) :
        RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val c = parent.context
        fun dp(v: Int) = (v * c.resources.displayMetrics.density).toInt()
        val card = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(226, 232, 240))
            }
        }
        val title = TextView(c).apply {
            textSize = 14f; maxLines = 2; setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(28, 42, 61))
        }
        val details = TextView(c).apply {
            textSize = 12f; setTextColor(Color.rgb(104, 119, 139))
            setPadding(0, dp(7), 0, dp(8))
        }
        val action = TextView(c).apply {
            text = "স্টক / মুছুন"; gravity = Gravity.CENTER; textSize = 11f
            setTextColor(Color.rgb(11, 59, 130)); setPadding(dp(6), dp(8), dp(6), dp(8))
            background = GradientDrawable().apply { setColor(Color.rgb(232, 240, 252)); cornerRadius = dp(9).toFloat() }
        }
        card.addView(title); card.addView(details); card.addView(action)
        return Holder(card, title, details, action)
    }
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val p = rows[position]
        holder.title.text = p.title
        holder.details.text = "স্টক: ${p.stock}\nসাপ্লায়ার: ${p.supplier_id.orEmpty()}"
        holder.action.setOnClickListener { onActions(p) }
        holder.card.setOnClickListener { onActions(p) }
    }
    override fun getItemCount() = rows.size
}
