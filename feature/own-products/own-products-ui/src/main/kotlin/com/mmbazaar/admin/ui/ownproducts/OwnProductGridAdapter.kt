package com.mmbazaar.admin.ui.ownproducts

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.domain.ownproducts.Product

/** Own-products grid renderer. It renders domain models and emits screen actions only. */
class OwnProductGridAdapter(
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit
) : RecyclerView.Adapter<OwnProductGridAdapter.Holder>() {
    private var rows: List<Product> = emptyList()
    fun submit(items: List<Product>) { rows = items.toList(); notifyDataSetChanged() }

    class Holder(val card: LinearLayout, val title: TextView, val details: TextView, val actions: OwnProductActionButtons) :
        RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(226, 232, 240))
            }
        }
        val title = TextView(context).apply {
            textSize = 14f; maxLines = 2
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(28, 42, 61))
        }
        val details = TextView(context).apply {
            textSize = 12f; setTextColor(Color.rgb(104, 119, 139))
            setPadding(0, dp(7), 0, dp(8))
        }
        val actions = OwnProductActionButtons(context)
        card.addView(title, LinearLayout.LayoutParams(-1, -2))
        card.addView(details, LinearLayout.LayoutParams(-1, -2))
        card.addView(actions, LinearLayout.LayoutParams(-1, -2))
        return Holder(card, title, details, actions)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = rows[position]
        holder.title.text = item.title
        holder.details.text = "৳${item.price}\nস্টক: ${item.stock}"
        holder.actions.bind({ onEdit(item) }, { onDelete(item) })
        holder.card.setOnClickListener { onEdit(item) }
    }
    override fun getItemCount() = rows.size
}

/** Reusable action strip with callbacks supplied by the owning screen. */
class OwnProductActionButtons(context: android.content.Context) : LinearLayout(context) {
    private val editButton = TextView(context)
    private val deleteButton = TextView(context)
    init {
        orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        editButton.apply {
            text = "সম্পাদনা"; textSize = 11f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(11, 59, 130)); setPadding(dp(7), dp(8), dp(7), dp(8))
            background = pill(Color.rgb(232, 240, 252))
        }
        deleteButton.apply {
            text = "মুছুন"; textSize = 11f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(177, 48, 61)); setPadding(dp(7), dp(8), dp(7), dp(8))
            background = pill(Color.rgb(255, 238, 239))
        }
        addView(editButton, LayoutParams(0, dp(34), 1f).apply { marginEnd = dp(5) })
        addView(deleteButton, LayoutParams(0, dp(34), 1f))
    }
    fun bind(edit: () -> Unit, delete: () -> Unit) {
        editButton.setOnClickListener { edit() }; deleteButton.setOnClickListener { delete() }
    }
    private fun pill(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(9).toFloat() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
