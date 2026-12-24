package com.mmbazaar.admin.ui.ownproducts

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.domain.ownproducts.Product
import kotlinx.coroutines.launch

/** Fully self-contained own-products page and editor. */
class OwnProductsFragment : Fragment() {
    companion object {
        private const val ARG_QUERY = "initial_query"
        fun newInstance(query: String? = null) = OwnProductsFragment().apply {
            arguments = Bundle().apply { putString(ARG_QUERY, query) }
        }
    }
    private val viewModel: OwnProductsViewModel by viewModels()
    private var adapter: OwnProductAdapter? = null
    private var query = ""
    private var countLabel: TextView? = null

    override fun onCreateView(inflater: android.view.LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        query = arguments?.getString(ARG_QUERY).orEmpty()
        val context = requireContext()
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(12)); setBackgroundColor(Color.rgb(246, 248, 252)) }
        val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(context).apply { text = "‹"; textSize = 30f; setTextColor(Color.rgb(28, 42, 61)); setOnClickListener { parentFragmentManager.popBackStack() } }, LinearLayout.LayoutParams(dp(44), dp(48)))
        header.addView(TextView(context).apply { text = "নিজস্ব পণ্য"; textSize = 20f; setTextColor(Color.rgb(28, 42, 61)); setTypeface(typeface, Typeface.BOLD) }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(context).apply { text = "রিফ্রেশ"; textSize = 12f; setTextColor(Color.rgb(11, 59, 130)); gravity = Gravity.CENTER; setPadding(dp(8), dp(10), dp(8), dp(10)); setOnClickListener { viewModel.refresh() } })
        header.addView(TextView(context).apply { text = "+ নতুন পণ্য"; textSize = 12f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(dp(10), dp(10), dp(10), dp(10)); background = GradientDrawable().apply { setColor(Color.rgb(11, 59, 130)); cornerRadius = dp(10).toFloat() }; setOnClickListener { showEditor(null) } })
        root.addView(header)
        root.addView(TextView(context).apply { text = "নিজস্ব পণ্য এখানে আলাদা ডাটাবেসে সংরক্ষিত হয়"; textSize = 12f; setTextColor(Color.rgb(104, 119, 139)); setPadding(0, dp(4), 0, dp(12)) })
        val search = EditText(context).apply { hint = "নিজস্ব পণ্য খুঁজুন"; setSingleLine(true); setPadding(dp(12), dp(10), dp(12), dp(10)); background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(12).toFloat(); setStroke(dp(1), Color.rgb(226, 232, 240)) } }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(10) })
        val count = TextView(context).apply { textSize = 12f; setTextColor(Color.rgb(104, 119, 139)) }; countLabel = count
        root.addView(count, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        val list = RecyclerView(context).apply { layoutManager = LinearLayoutManager(context); setHasFixedSize(true) }
        adapter = OwnProductAdapter(::showEditor, ::confirmDelete)
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { query = s?.toString()?.trim().orEmpty(); render() }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        search.setText(query)
        return root
    }

    private fun showEditor(existing: Product?) {
        OwnProductFormBottomSheet.newInstance(existing?.id)
            .show(parentFragmentManager, "ownProductForm")
    }

    private fun confirmDelete(product: Product) {
        AlertDialog.Builder(requireContext()).setTitle("নিজস্ব পণ্য মুছবেন?")
            .setMessage(product.title).setNegativeButton("বাতিল", null)
            .setPositiveButton("মুছুন") { _, _ -> viewModel.deleteProduct(product.id) }.show()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        parentFragmentManager.setFragmentResultListener(
            OwnProductFormBottomSheet.RESULT_KEY,
            viewLifecycleOwner
        ) { _, _ -> viewModel.refresh() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.products.collect { render() } }
                launch { viewModel.loading.collect { render() } }
                launch { viewModel.error.collect { render() } }
            }
        }
        viewModel.refresh()
    }

    private fun render() {
        val rows = viewModel.products.value.filter { query.isBlank() || it.title.contains(query, true) }
        countLabel?.text = viewModel.error.value?.let { "লোড/সংরক্ষণ সমস্যা: $it" } ?: if (viewModel.loading.value) "নিজস্ব পণ্য লোড হচ্ছে…" else "মোট ${rows.size} টি নিজস্ব পণ্য"
        adapter?.submit(rows)
    }

    override fun onDestroyView() { adapter = null; countLabel = null; super.onDestroyView() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

private class OwnProductAdapter(
    private val onClick: (Product) -> Unit,
    private val onLongClick: (Product) -> Unit
) : RecyclerView.Adapter<OwnProductAdapter.Holder>() {
    private var items: List<Product> = emptyList()
    fun submit(rows: List<Product>) { items = rows; notifyDataSetChanged() }
    class Holder(val label: TextView) : RecyclerView.ViewHolder(label)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val label = TextView(parent.context).apply { textSize = 14f; setTextColor(Color.rgb(28, 42, 61)); setPadding((14 * resources.displayMetrics.density).toInt(), (13 * resources.displayMetrics.density).toInt(), (14 * resources.displayMetrics.density).toInt(), (13 * resources.displayMetrics.density).toInt()); background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 12f; setStroke(1, Color.rgb(226, 232, 240)) } }
        return Holder(label)
    }
    override fun getItemCount() = items.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val product = items[position]
        holder.label.text = "${product.title}\nমূল্য: ৳${product.price} • স্টক: ${product.stock}\nট্যাপ: সম্পাদনা | লং-প্রেস: মুছুন"
        holder.label.setOnClickListener { onClick(product) }
        holder.label.setOnLongClickListener { onLongClick(product); true }
    }
}
