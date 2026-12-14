package com.mmbazaar.admin.ui.marketing
import android.app.AlertDialog
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import com.mmbazaar.admin.util.AdminUtils
internal fun MarketingManagementFragment.confirmDestructive(title:String,message:String,danger:Boolean=true,onConfirm:()->Unit) {
 val d=AlertDialog.Builder(requireContext()).setTitle(title).setMessage(message).setNegativeButton("বাতিল",null).setPositiveButton("নিশ্চিত করুন"){_,_->onConfirm()}.create()
 d.setOnShowListener { d.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(if(danger) android.graphics.Color.rgb(190,55,55) else android.graphics.Color.rgb(23,107,80)) }
 d.show()
}
internal fun MarketingManagementFragment.formContainer()=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(10),dp(18),dp(18));clipToPadding=false}
internal fun MarketingManagementFragment.formScroll(content:View)=ScrollView(requireContext()).apply{isFillViewport=true;addView(content)}
internal fun MarketingManagementFragment.supplierField(container:LinearLayout,label:String,value:String="",inputType:Int=android.text.InputType.TYPE_CLASS_TEXT):EditText {
 val f=EditText(requireContext()).apply{hint=label;setText(value);this.inputType=inputType;AdminUtils.styleFormField(this)}
 container.addView(f,LinearLayout.LayoutParams(-1,dp(54)).apply{bottomMargin=dp(6)})
 return f
}
internal fun MarketingManagementFragment.showValidatedForm(builder:AlertDialog.Builder,validate:()->String?,onSave:()->Unit) {
 val d=builder.setPositiveButton("সেভ",null).setNegativeButton("বাতিল",null).create()
 d.setOnShowListener { d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { val e=validate();if(e!=null) marketingViewModel.showMsg(e,true) else {d.dismiss();onSave()} } }
 d.show();d.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
 d.window?.setLayout(minOf(resources.displayMetrics.widthPixels-dp(28),dp(560)),android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
}
