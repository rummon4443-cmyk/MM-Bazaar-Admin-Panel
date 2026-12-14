package com.mmbazaar.admin.ui.dashboard
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
class DashboardSectionAdapter(private val sectionView: View) : RecyclerView.Adapter<DashboardSectionAdapter.Holder>() {
 class Holder(view: View) : RecyclerView.ViewHolder(view)
 override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(sectionView)
 override fun onBindViewHolder(holder: Holder, position: Int) = Unit
 override fun getItemCount() = 1
}
