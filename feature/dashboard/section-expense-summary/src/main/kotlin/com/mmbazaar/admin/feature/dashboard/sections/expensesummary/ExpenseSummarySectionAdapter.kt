package com.mmbazaar.admin.feature.dashboard.sections.expensesummary

import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

/** Owns the single root row for this independently packaged dashboard section. */
class ExpenseSummarySectionAdapter(private val sectionRoot: View) : RecyclerView.Adapter<ExpenseSummarySectionAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder = Holder(sectionRoot)
    override fun onBindViewHolder(holder: Holder, position: Int) = Unit
    override fun getItemCount(): Int = 1
}
