package com.mmbazaar.admin.ui.marketing
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.button.MaterialButton
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.presentation.databinding.FragmentListWithFabBinding
import com.mmbazaar.admin.presentation.databinding.ItemSimpleRowBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
class MarketingManagementFragment:Fragment(R.layout.fragment_list_with_fab){
 private var _binding:FragmentListWithFabBinding?=null
 private val binding get()=_binding!!
 internal val marketingViewModel:MarketingViewModel by activityViewModels()
 private var query=""
 private var job:Job?=null
 private var refreshing=false
 companion object{fun newInstance(key:String)=MarketingManagementFragment().apply{arguments=Bundle().apply{putString("KEY",key)}}}
 override fun onViewCreated(view:View,savedInstanceState:Bundle?){
  super.onViewCreated(view,savedInstanceState);_binding=FragmentListWithFabBinding.bind(view)
  val key=arguments?.getString("KEY")?:return
  if(key !in setOf("banners","ads","coupons","bundles")){parentFragmentManager.popBackStack();return}
  val adapter=MarketingAdapter{count->binding.tvSecCount.text="$count টি";binding.tvSecEmpty.visibility=if(count==0)View.VISIBLE else View.GONE;binding.rvSecList.visibility=if(count==0)View.GONE else View.VISIBLE;binding.tvSecEmpty.text=if(query.isNotBlank())"কোনো ফলাফল পাওয়া যায়নি" else "এখনো কোনো তথ্য যোগ করা হয়নি"}
  binding.rvSecList.layoutManager=LinearLayoutManager(requireContext());binding.rvSecList.setHasFixedSize(true);binding.rvSecList.adapter=adapter
  binding.btnSecBack.setOnClickListener{parentFragmentManager.popBackStack()}
  binding.tvSecHeader.text=mapOf("banners" to "🎨 ব্যানার","ads" to "📣 বিজ্ঞাপন","coupons" to "🎟️ কুপন","bundles" to "🎁 বান্ডেল ও হোম অফার")[key].orEmpty()
  binding.tvSecDescription.text=mapOf("banners" to "হোমপেজের স্লাইডার ব্যানার পরিচালনা করুন","ads" to "হোম স্ক্রিনের বিজ্ঞাপন, ছবি, CTA, লিংক ও সক্রিয়তা নিয়ন্ত্রণ করুন","coupons" to "ডিসকাউন্ট কোড, সীমা ও ব্যবহার পর্যবেক্ষণ করুন","bundles" to "বান্ডেল তৈরি করুন এবং হোমপেজ অফার আপডেট করুন")[key].orEmpty()
  binding.fabAdd.visibility=View.VISIBLE;binding.fabAdd.text=if(key=="bundles")"＋ বান্ডেল / অফার" else "＋ নতুন যোগ করুন"
  binding.fabAdd.setOnClickListener{when(key){"banners"->showBannerDialog(null);"ads"->showAdDialog(null);"coupons"->showCouponDialog(null);"bundles"->showBundleOrOfferDialog()}}
  binding.swipeRefreshList.setOnRefreshListener{refresh()};binding.btnSecRefresh.setOnClickListener{refresh()}
  binding.etSecSearch.doAfterTextChanged{query=it?.toString()?.trim()?.lowercase().orEmpty();render(key,adapter)}
  viewLifecycleOwner.lifecycleScope.launch{viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED){marketingViewModel.toastEvent.collect{(m,_)->android.widget.Toast.makeText(requireContext(),m,android.widget.Toast.LENGTH_SHORT).show()}}}
  render(key,adapter);marketingViewModel.refresh()
 }
 private fun refresh(){if(refreshing)return;refreshing=true;_binding?.swipeRefreshList?.isRefreshing=true;_binding?.btnSecRefresh?.isEnabled=false
  viewLifecycleOwner.lifecycleScope.launch{marketingViewModel.refresh().join();marketingViewModel.showMsg("তালিকা আপডেট হয়েছে");refreshing=false;_binding?.swipeRefreshList?.isRefreshing=false;_binding?.btnSecRefresh?.isEnabled=true}
 }
 private fun render(key:String,adapter:MarketingAdapter){job?.cancel();job=viewLifecycleOwner.lifecycleScope.launch{when(key){
  "banners"->marketingViewModel.banners.collectLatest{rows->adapter.submit(filter(rows.map{MarketingRow(it.title.ifBlank{"ব্যানার"},"অর্ডার: ${it.sort_order} • ${if(it.is_active)"সক্রিয়" else "নিষ্ক্রিয়"}",it.image_url.takeUnless{u->u.startsWith("mmbazaar-banner://")},if(it.image_url.startsWith("mmbazaar-banner://"))"BRAND" else null,listOf("এডিট" to{showBannerDialog(it)},"ডিলিট" to{confirmDestructive("ব্যানার ডিলিট","এই ব্যানারটি মুছে ফেলবেন?"){marketingViewModel.runTask("ব্যানার ডিলিট হয়েছে"){marketingViewModel.deleteBanner(it.id)}}}))})}
  "ads"->marketingViewModel.ads.collectLatest{rows->adapter.submit(filter(rows.map{MarketingRow(it.title.ifBlank{"হোম বিজ্ঞাপন"},"${it.subtitle}\n${if(it.is_active)"সক্রিয়" else "নিষ্ক্রিয়"} • অর্ডার: ${it.sort_order}",it.image_url,it.badge_text,listOf("এডিট" to{showAdDialog(it)},"ডিলিট" to{confirmDestructive("বিজ্ঞাপন ডিলিট","বিজ্ঞাপনটি মুছে ফেলবেন?"){marketingViewModel.runTask("বিজ্ঞাপন ডিলিট হয়েছে"){marketingViewModel.deleteAd(it.id)}}}))})}
  "coupons"->marketingViewModel.coupons.collectLatest{rows->adapter.submit(filter(rows.map{MarketingRow(it.code,"${if(it.type=="percent")"${it.value}%" else "৳${it.value}"} • ব্যবহার: ${it.used_count}/${it.usage_limit?:"∞"}",actions=listOf("এডিট" to{showCouponDialog(it)},"ডিলিট" to{confirmDestructive("কুপন ডিলিট","কুপনটি মুছে ফেলবেন?"){marketingViewModel.runTask("কুপন ডিলিট হয়েছে"){marketingViewModel.deleteCoupon(it.id)}}}))})}
  "bundles"->marketingViewModel.bundles.collectLatest{rows->adapter.submit(filter(rows.map{MarketingRow(it.name,"৳${it.price.toInt()} • ${it.products.size} টি প্রোডাক্ট",actions=listOf("এডিট" to{showBundleDialog(it)},"ডিলিট" to{confirmDestructive("বান্ডেল ডিলিট","বান্ডেলটি মুছে ফেলবেন?"){marketingViewModel.runTask("বান্ডেল ডিলিট হয়েছে"){marketingViewModel.deleteBundle(it.id)}}}))})}
 }}
 }
 private fun filter(rows:List<MarketingRow>)=if(query.isBlank())rows else rows.filter{it.title.contains(query,true)||it.subtitle.contains(query,true)||it.badge?.contains(query,true)==true}
 internal fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 override fun onDestroyView(){job?.cancel();_binding=null;super.onDestroyView()}
 private data class MarketingRow(val title:String,val subtitle:String,val image:String?=null,val badge:String?=null,val actions:List<Pair<String,()->Unit>> = emptyList())
 private inner class MarketingAdapter(val countChanged:(Int)->Unit):RecyclerView.Adapter<MarketingAdapter.VH>(){
  var rows=emptyList<MarketingRow>()
  fun submit(items:List<MarketingRow>){rows=items;notifyDataSetChanged();countChanged(items.size)}
  inner class VH(val b:ItemSimpleRowBinding):RecyclerView.ViewHolder(b.root)
  override fun onCreateViewHolder(p:ViewGroup,t:Int)=VH(ItemSimpleRowBinding.inflate(LayoutInflater.from(p.context),p,false))
  override fun getItemCount()=rows.size
  override fun onBindViewHolder(h:VH,pos:Int){val row=rows[pos];with(h.b){tvRowTitle.text=row.title;tvRowSubtitle.text=row.subtitle;ivThumb.visibility=if(row.image==null)View.GONE else View.VISIBLE;row.image?.let{ivThumb.load(it)};tvRowBadge.visibility=if(row.badge==null)View.GONE else View.VISIBLE;tvRowBadge.text=row.badge;llRowActions.removeAllViews();row.actions.forEach{(label,action)->val b=MaterialButton(root.context,null,com.google.android.material.R.attr.materialButtonOutlinedStyle).apply{text=label;isAllCaps=false;minWidth=0;minHeight=dp(38);insetTop=0;insetBottom=0;setOnClickListener{action()}};llRowActions.addView(b,LinearLayout.LayoutParams(-2,-2))}}}
 }
}
