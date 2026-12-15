package com.mmbazaar.admin.catalogstudio

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.mmbazaar.admin.catalogstudio.data.*
import com.mmbazaar.admin.data.remote.SupabaseClientProvider
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.File
import java.io.FileOutputStream

class CatalogStudioActivity:AppCompatActivity(){
 private lateinit var repo:CatalogStudioRepository
 private lateinit var root:LinearLayout
 private lateinit var list:LinearLayout
 private var data:List<StudioCatalog> = emptyList()
 private val navy=0xFF102A56.toInt()
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  repo=CatalogStudioRepository((application as SupabaseClientProvider).supabaseClient)
  root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xFFF4F6FA.toInt())}
  val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(12));setBackgroundColor(navy)}
  header.addView(TextView(this).apply{text="MM BAZAAR / CATALOG STUDIO";textSize=17f;typeface=Typeface.DEFAULT_BOLD;setTextColor(-1)},LinearLayout.LayoutParams(0,-2,1f))
  header.addView(MaterialButton(this).apply{text="বন্ধ";setOnClickListener{finish()}});root.addView(header)
  val scroll=ScrollView(this);val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(16),dp(16),dp(24))}
  scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  body.addView(TextView(this).apply{text="Marketing ও Business Catalog আলাদাভাবে পরিচালনা করুন";textSize=14f;setTextColor(0xFF526174.toInt())})
  val stats=MaterialCardView(this).apply{radius=dp(16).toFloat();cardElevation=dp(1).toFloat();setCardBackgroundColor(-1)}
  stats.addView(TextView(this).apply{tag="stats";text="লোড হচ্ছে...";textSize=14f;setTextColor(navy);setPadding(dp(16),dp(16),dp(16),dp(16))})
  body.addView(stats,margin(0,12,0,12))
  body.addView(MaterialButton(this).apply{text="+ নতুন ক্যাটালগ";setBackgroundColor(navy);setTextColor(-1);setOnClickListener{wizard()}},margin(0,0,0,14))
  body.addView(TextView(this).apply{text="সংরক্ষিত ক্যাটালগ";textSize=18f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)},margin(0,0,0,8))
  list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};body.addView(list);setContentView(root);refresh()
 }
 private fun refresh(){lifecycleScope.launch{runCatching{repo.catalogs()}.onSuccess{data=it;render()}.onFailure{toast("ক্যাটালগ লোড হয়নি: ${it.message}",true)}}}
 private fun render(){
  root.findViewWithTag<TextView>("stats").text="মোট ${data.size} • Published ${data.count{it.status=="published"}} • Business ${data.count{it.mode=="business"}} • Draft ${data.count{it.status=="draft"}}"
  list.removeAllViews()
  if(data.isEmpty())list.addView(TextView(this).apply{text="এখনো কোনো ক্যাটালগ নেই। নতুন ক্যাটালগ তৈরি করুন।";setTextColor(0xFF64748B.toInt());setPadding(dp(10),dp(24),dp(10),dp(24))})
  data.forEach{c->
   val card=MaterialCardView(this).apply{radius=dp(16).toFloat();cardElevation=dp(2).toFloat();setCardBackgroundColor(-1)}
   val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(14),dp(14),dp(12))}
   box.addView(TextView(this).apply{text=c.title;textSize=17f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)})
   box.addView(TextView(this).apply{text="${c.mode.uppercase()} • ${c.template.replace('_',' ')} • ${c.status.uppercase()}";textSize=11f;setTextColor(0xFF64748B.toInt());setPadding(0,dp(4),0,dp(8))})
   val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   row.addView(action("PDF"){exportPdf(c)},weight());row.addView(action("CSV"){exportCsv(c)},weight())
   if(c.mode=="marketing")row.addView(action(if(c.status=="published")"Unpublish" else "Publish"){lifecycleScope.launch{runCatching{repo.publish(c,c.status!="published")}.onSuccess{refresh()}.onFailure{toast(it.message?:"Publish failed",true)}}},weight())
   box.addView(row)
   val row2=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   row2.addView(action("Duplicate"){lifecycleScope.launch{runCatching{repo.duplicate(c)}.onSuccess{refresh()}.onFailure{toast(it.message?:"Copy failed",true)}}},weight())
   row2.addView(action("Delete"){AlertDialog.Builder(this@CatalogStudioActivity).setTitle("ক্যাটালগ মুছবেন?").setMessage(c.title).setNegativeButton("বাতিল",null).setPositiveButton("মুছুন"){_,_->lifecycleScope.launch{runCatching{repo.delete(c.id)}.onSuccess{refresh()}.onFailure{toast(it.message?:"Delete failed",true)}}}.show()},weight())
   if(c.status=="published"&&c.slug.isNotBlank())row2.addView(TextView(this).apply{text="Slug: ${c.slug}";textSize=10f;setTextColor(0xFF168253.toInt());gravity=Gravity.CENTER_VERTICAL},LinearLayout.LayoutParams(0,-2,1f))
   box.addView(row2);card.addView(box);list.addView(card,margin(0,0,0,12))
  }
 }
 private fun wizard(){
  val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(8),dp(18),dp(4))}
  val name=EditText(this).apply{hint="ক্যাটালগের নাম";setSingleLine(true)}
  val desc=EditText(this).apply{hint="বিবরণ";minLines=2}
  val modes=RadioGroup(this).apply{orientation=RadioGroup.VERTICAL
   addView(RadioButton(this@CatalogStudioActivity).apply{id=View.generateViewId();text="Marketing Catalog";isChecked=true})
   addView(RadioButton(this@CatalogStudioActivity).apply{id=View.generateViewId();text="Business Catalog";tag="business"})
  }
  val spinner=Spinner(this).apply{adapter=ArrayAdapter(this@CatalogStudioActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Premium Gold","Modern Minimal","Fashion Collection","Wholesale","Simple List"))}
  form.addView(name);form.addView(desc);form.addView(TextView(this).apply{text="ক্যাটালগের ধরন";setTextColor(navy)});form.addView(modes);form.addView(TextView(this).apply{text="ডিজাইন টেমপ্লেট";setTextColor(navy)});form.addView(spinner)
  val dialog=AlertDialog.Builder(this).setTitle("নতুন ক্যাটালগ").setView(form).setNegativeButton("বাতিল",null).setPositiveButton("পণ্য বাছাই",null).create()
  dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   val title=name.text.toString().trim();if(title.isBlank()){name.error="নাম লিখুন";return@setOnClickListener}
   val mode=if(modes.findViewById<RadioButton>(modes.checkedRadioButtonId)?.tag=="business")"business" else "marketing"
   val template=listOf("premium_gold","modern_minimal","fashion_collection","wholesale","simple_list")[spinner.selectedItemPosition]
   val description=desc.text.toString();dialog.dismiss()
   lifecycleScope.launch{runCatching{repo.products()}.onSuccess{products->if(products.isEmpty())toast("কোনো সক্রিয় পণ্য নেই",true)else choose(title,description,mode,template,products)}.onFailure{toast("পণ্য লোড হয়নি: ${it.message}",true)}}
  }};dialog.show()
 }
 private fun choose(title:String,desc:String,mode:String,template:String,products:List<StudioProduct>){
  val checked=BooleanArray(products.size){true}
  AlertDialog.Builder(this).setTitle("পণ্য নির্বাচন • ${products.size}টি")
   .setMultiChoiceItems(products.map{"${it.title} • ৳${it.price.toInt()}"}.toTypedArray(),checked){_,i,on->checked[i]=on}
   .setNegativeButton("বাতিল",null).setPositiveButton("ক্যাটালগ তৈরি"){_,_->lifecycleScope.launch{runCatching{repo.create(title,desc,mode,template,products.filterIndexed{i,_->checked[i]})}.onSuccess{toast("ক্যাটালগ তৈরি হয়েছে");refresh()}.onFailure{toast(it.message?:"Create failed",true)}}}.show()
 }
 private fun exportPdf(c:StudioCatalog){lifecycleScope.launch{runCatching{
  val items=repo.items(c.id);val doc=PdfDocument()
  val heading=Paint(3).apply{color=navy;textSize=22f;typeface=Typeface.DEFAULT_BOLD};val body=Paint(3).apply{color=0xFF26364B.toInt();textSize=11f}
  var index=0;var pageNo=1
  while(index<items.size||(items.isEmpty()&&pageNo==1)){
   val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create());page.canvas.drawColor(-1)
   page.canvas.drawText("MM BAZAAR",38f,42f,body);page.canvas.drawText(c.title.take(42),38f,78f,heading)
   var y=125f;repeat(24){if(index<items.size){val r=items[index++].snapshot;val title=r["title"]?.jsonPrimitive?.content.orEmpty();val price=r["price"]?.jsonPrimitive?.content.orEmpty();page.canvas.drawText("$index. ${title.take(48)}",40f,y,body);if(c.mode=="marketing")page.canvas.drawText("৳$price",490f,y,body);y+=27f}}
   page.canvas.drawText("Page $pageNo",500f,820f,body);doc.finishPage(page);pageNo++
  }
  val file=File(cacheDir,"catalog_${c.id.take(8)}.pdf");FileOutputStream(file).use{doc.writeTo(it)};doc.close();repo.logExport(c.id,"pdf",file.name);share(file,"application/pdf",c.title)
 }.onFailure{toast("PDF তৈরি হয়নি: ${it.message}",true)}}}
 private fun exportCsv(c:StudioCatalog){lifecycleScope.launch{runCatching{
  val items=repo.items(c.id);val file=File(cacheDir,"catalog_${c.id.take(8)}.csv")
  FileOutputStream(file).bufferedWriter(Charsets.UTF_8).use{out->
   out.write("\uFEFF");out.appendLine((if(c.mode=="business")listOf("Product","Selling Price","Purchase Price","Stock","Product ID")else listOf("Product","Price","Old Price","Description","Product ID")).joinToString(","){quote(it)})
   items.forEach{item->val r=item.snapshot;val fields=if(c.mode=="business"){val b=repo.business(c.id,item.productId);listOf(r.v("title"),r.v("price"),b.first,b.second,item.productId)}else listOf(r.v("title"),r.v("price"),r.v("old_price"),r.v("description"),item.productId);out.appendLine(fields.joinToString(","){quote(it)})}
  };repo.logExport(c.id,"csv",file.name);share(file,"text/csv",c.title)
 }.onFailure{toast("CSV তৈরি হয়নি: ${it.message}",true)}}}
 private fun share(file:File,mime:String,title:String){val uri:Uri=FileProvider.getUriForFile(this,"$packageName.fileprovider",file);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type=mime;putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_SUBJECT,title);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"ক্যাটালগ শেয়ার করুন"))}
 private fun action(t:String,click:()->Unit)=MaterialButton(this).apply{text=t;textSize=10f;minHeight=dp(36);setPadding(dp(3),0,dp(3),0);setOnClickListener{click()}}
 private fun toast(t:String,e:Boolean=false)=Toast.makeText(this,t,if(e)Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun margin(l:Int,t:Int,r:Int,b:Int)=LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(l),dp(t),dp(r),dp(b))}
 private fun weight()=LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)}
}
private fun JsonObject.v(k:String)=this[k]?.jsonPrimitive?.contentOrNull.orEmpty()
private fun quote(s:String)="\"" + s.replace("\"","\"\"") + "\""
