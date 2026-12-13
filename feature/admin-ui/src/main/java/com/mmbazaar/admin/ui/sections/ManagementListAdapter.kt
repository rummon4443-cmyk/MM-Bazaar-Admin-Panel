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



data class RowUi(
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val badge: String? = null,
    val actions: List<Pair<String, () -> Unit>> = emptyList(),
    val onRowClick: (() -> Unit)? = null
)

internal class SimpleRowAdapter(
    private val onCountChanged: (Int) -> Unit
) : RecyclerView.Adapter<SimpleRowAdapter.VH>() {
    private var list = emptyList<RowUi>()
    fun submit(items: List<RowUi>) {
        list = items
        notifyDataSetChanged()
        onCountChanged(items.size)
    }
    inner class VH(val b: ItemSimpleRowBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemSimpleRowBinding.inflate(LayoutInflater.from(p.context), p, false))
    override fun getItemCount() = list.size
    override fun onBindViewHolder(h: VH, pos: Int) {
        val r = list[pos]
        with(h.b) {
            val isResellhat = r.badge == "LIVE REPORT"
            tvRowTitle.text = r.title
            tvRowSubtitle.text = r.subtitle
            tvRowTitle.setTextColor(if (isResellhat) android.graphics.Color.rgb(20, 43, 68) else android.graphics.Color.rgb(41, 45, 50))
            ivThumb.visibility = if (r.imageUrl != null) View.VISIBLE else View.GONE
            if (r.imageUrl != null) ivThumb.load(r.imageUrl)
            tvRowBadge.visibility = if (r.badge != null) View.VISIBLE else View.GONE
            tvRowBadge.text = r.badge
            tvRowBadge.setTextColor(
                if (isResellhat) android.graphics.Color.rgb(23, 107, 80)
                else android.graphics.Color.WHITE
            )
            tvRowBadge.setBackgroundColor(
                if (isResellhat) android.graphics.Color.rgb(220, 241, 231)
                else android.graphics.Color.rgb(190, 55, 55)
            )
            root.strokeColor = android.graphics.Color.rgb(226, 232, 240)
            root.strokeWidth = (1 * root.resources.displayMetrics.density).toInt()
            root.radius = 16f * root.resources.displayMetrics.density
            root.cardElevation = if (isResellhat) 3f * root.resources.displayMetrics.density else 1f * root.resources.displayMetrics.density
            llRowActions.removeAllViews()
            r.actions.forEachIndexed { index, pair ->
                val (lbl, act) = pair
                val actionButton = MaterialButton(
                    root.context,
                    null,
                    if (isResellhat && index == 0) com.google.android.material.R.attr.materialButtonStyle
                    else com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = lbl
                    textSize = 11f
                    isAllCaps = false
                    cornerRadius = (12 * root.resources.displayMetrics.density).toInt()
                    insetTop = 0
                    insetBottom = 0
                    minWidth = 0
                    minHeight = (38 * root.resources.displayMetrics.density).toInt()
                    setPadding(
                        (12 * root.resources.displayMetrics.density).toInt(), 0,
                        (12 * root.resources.displayMetrics.density).toInt(), 0
                    )
                    val isDangerAction = lbl.contains("ডিলিট") ||
                        lbl.contains("রিসেট") ||
                        lbl.contains("রিজেক্ট") ||
                        lbl == "ব্লক"
                    val isPositiveAction = lbl.contains("অ্যাপ্রুভ") ||
                        lbl.contains("আনব্লক") ||
                        lbl.contains("পেমেন্ট") ||
                        lbl.contains("WA")
                    when {
                        isResellhat && index == 0 -> {
                            setBackgroundColor(android.graphics.Color.rgb(23, 107, 80))
                            setTextColor(android.graphics.Color.WHITE)
                        }
                        isDangerAction -> {
                            setTextColor(android.graphics.Color.rgb(180, 55, 55))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(238, 202, 202))
                        }
                        isPositiveAction -> {
                            setTextColor(android.graphics.Color.rgb(23, 107, 80))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(190, 220, 203))
                        }
                        else -> {
                            setTextColor(android.graphics.Color.rgb(49, 68, 92))
                            strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.rgb(215, 224, 235))
                        }
                    }
                    contentDescription = lbl
                    setOnClickListener { act() }
                }
                llRowActions.addView(actionButton, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (6 * root.resources.displayMetrics.density).toInt()
                })
            }
            root.isClickable = r.onRowClick != null
            root.setOnClickListener { r.onRowClick?.invoke() }
        }
    }
}
