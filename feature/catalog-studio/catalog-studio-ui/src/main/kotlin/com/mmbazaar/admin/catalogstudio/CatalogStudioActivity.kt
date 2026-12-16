package com.mmbazaar.admin.catalogstudio

import android.app.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.net.HttpURLConnection
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CatalogStudioActivity:AppCompatActivity(){
 private lateinit var repo:CatalogStudioRepository
 private lateinit var root:LinearLayout
 private lateinit var list:LinearLayout
 private var data:List<StudioCatalog> = emptyList()
 private var loadingDialog:Dialog?=null
 private var loadingText:TextView?=null
 private var taskRunning=false
 private val navy=0xFF102A56.toInt()
 private val storefrontBase="https://mm-bazaar-catalog.pages.dev"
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
 override fun onDestroy(){hideLoading();super.onDestroy()}
 private fun shareCatalogLink(c:StudioCatalog){
  val url="$storefrontBase/${Uri.encode(c.slug)}"
  val intent=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_SUBJECT,c.title);putExtra(Intent.EXTRA_TEXT,c.title+"\n"+url)}
  startActivity(Intent.createChooser(intent,"ক্যাটালগ লিংক শেয়ার করুন"))
 }
 private fun showLoading(message:String){
  if(isFinishing||isDestroyed)return
  if(loadingDialog?.isShowing==true){loadingText?.text=message;return}
  val dialog=Dialog(this)
  val panel=MaterialCardView(this).apply{
   radius=dp(16).toFloat();cardElevation=dp(8).toFloat();setCardBackgroundColor(-1)
  }
  val content=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(22),dp(20),dp(22),dp(20))}
  content.addView(ProgressBar(this),LinearLayout.LayoutParams(dp(28),dp(28)))
  val label=TextView(this).apply{text=message;textSize=14f;setTextColor(navy);setPadding(dp(14),0,0,0)}
  loadingText=label
  content.addView(label,LinearLayout.LayoutParams(0,-2,1f))
  panel.addView(content)
  dialog.setContentView(panel);dialog.setCancelable(false);dialog.setCanceledOnTouchOutside(false)
  dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
  dialog.show()
  dialog.window?.setLayout(dp(300),WindowManager.LayoutParams.WRAP_CONTENT)
  loadingDialog=dialog
 }
 private fun updateLoading(message:String){runOnUiThread{if(!isFinishing&&!isDestroyed)loadingText?.text=message}}
 private fun hideLoading(){runCatching{loadingDialog?.dismiss()};loadingDialog=null;loadingText=null}
 private fun refresh()=runTask("ক্যাটালগ লোড হচ্ছে…","ক্যাটালগ লোড হয়নি"){data=repo.catalogs();render()}
 private fun runTask(message:String,errorPrefix:String,task:suspend()->Unit){
  if(taskRunning)return
  lifecycleScope.launch{
   if(taskRunning)return@launch
   taskRunning=true
   showLoading(message)
   try{task()}catch(t:Throwable){if(t !is kotlinx.coroutines.CancellationException)toast("$errorPrefix: ${t.message?: "অজানা সমস্যা"}",true)}
   finally{taskRunning=false;hideLoading()}
  }
 }
 private fun pageDialog(title:String,content:View,primaryText:String?=null,onPrimary:(()->Boolean)?=null,onClose:(()->Unit)?=null):Dialog{
  val dialog=Dialog(this)
  val page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(0xFFF4F6FA.toInt())}
  val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(18),dp(16),dp(12),dp(16));setBackgroundColor(navy)}
  header.addView(TextView(this).apply{text=title;textSize=18f;typeface=Typeface.DEFAULT_BOLD;setTextColor(-1)},LinearLayout.LayoutParams(0,-2,1f))
  header.addView(MaterialButton(this).apply{text="✕";minWidth=dp(44);setOnClickListener{onClose?.invoke();dialog.dismiss()} })
  page.addView(header)
  val scroll=ScrollView(this).apply{isFillViewport=true;addView(content)}
  page.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  if(primaryText!=null&&onPrimary!=null){
   val footer=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.END;setPadding(dp(12),dp(10),dp(12),dp(10));setBackgroundColor(-1)}
   footer.addView(MaterialButton(this).apply{text="বন্ধ";setOnClickListener{dialog.dismiss()}},LinearLayout.LayoutParams(0,-2,1f))
   footer.addView(MaterialButton(this).apply{text=primaryText;setBackgroundColor(navy);setTextColor(-1);setOnClickListener{if(onPrimary())dialog.dismiss()}},LinearLayout.LayoutParams(0,-2,1f))
   page.addView(footer)
  }
  dialog.setContentView(page)
  dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT)
  dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
  dialog.show()
  dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT)
  dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
  return dialog
 }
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
   row.addView(action("Preview"){previewCatalog(c)},weight());row.addView(action("Edit"){editCatalog(c)},weight());row.addView(action("History"){showExportHistory(c)},weight())
   val exportRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   exportRow.addView(action("PDF"){exportPdf(c)},weight());exportRow.addView(action("CSV"){exportCsv(c)},weight());exportRow.addView(action("XLSX"){exportXlsx(c)},weight());exportRow.addView(action("PNG"){exportImages(c,"png")},weight());exportRow.addView(action("JPG"){exportImages(c,"jpg")},weight())
   if(c.mode=="marketing")row.addView(action(if(c.status=="published")"Unpublish" else "Publish"){runTask(if(c.status=="published")"Unpublish হচ্ছে…" else "Publish হচ্ছে…","Publish failed"){repo.publish(c,c.status!="published");data=repo.catalogs();render()}},weight())
   box.addView(row)
   box.addView(exportRow)
   val row2=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   if(c.mode=="business")row2.addView(action("Items"){editBusinessItems(c)},weight())
   row2.addView(action("Duplicate"){runTask("ক্যাটালগ কপি হচ্ছে…","Copy failed"){repo.duplicate(c);data=repo.catalogs();render()}},weight())
   row2.addView(action("Delete"){AlertDialog.Builder(this@CatalogStudioActivity).setTitle("ক্যাটালগ মুছবেন?").setMessage(c.title).setNegativeButton("বাতিল",null).setPositiveButton("মুছুন"){_,_->runTask("ক্যাটালগ মুছে ফেলা হচ্ছে…","Delete failed"){repo.delete(c.id);data=repo.catalogs();render()}}.show()},weight())
   if(c.mode=="marketing"&&c.status=="published"&&c.slug.isNotBlank())row2.addView(action("Share Link"){shareCatalogLink(c)},weight())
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
  pageDialog("নতুন ক্যাটালগ",form,"পণ্য বাছাই",onPrimary={
   val title=name.text.toString().trim();if(title.isBlank()){name.error="নাম লিখুন";return@pageDialog false}
   val mode=if(modes.findViewById<RadioButton>(modes.checkedRadioButtonId)?.tag=="business")"business" else "marketing"
   val template=listOf("premium_gold","modern_minimal","fashion_collection","wholesale","simple_list")[spinner.selectedItemPosition]
   val description=desc.text.toString()
   runTask("প্রথম ১০০টি পণ্য লোড হচ্ছে…","পণ্য লোড হয়নি"){
    val products=repo.products(offset=0,limit=100)
    if(products.isEmpty())toast("কোনো সক্রিয় পণ্য নেই",true)else choose(title,description,mode,template,products)
   }
   true
  })
 }
 private fun choose(title:String,desc:String,mode:String,template:String,firstPage:List<StudioProduct>){
  val selected=linkedMapOf<String,StudioProduct>()
  fun showPage(offset:Int,products:List<StudioProduct>){
   val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(16),dp(16),dp(24))}
   content.addView(TextView(this).apply{text="পণ্য নির্বাচন • ${offset+1}-${offset+products.size}";textSize=18f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)})
   val selectedCount=TextView(this).apply{text="নির্বাচিত: ${selected.size}টি পণ্য";textSize=13f;setTextColor(0xFF64748B.toInt());setPadding(0,dp(6),0,dp(12))}
   content.addView(selectedCount)
   products.forEach{product->
    content.addView(CheckBox(this).apply{
     text="${product.title} • ৳${product.price.toInt()}"
     isChecked=selected.containsKey(product.id)
     setOnCheckedChangeListener{_,checked->
      if(checked)selected[product.id]=product else selected.remove(product.id)
      selectedCount.text="নির্বাচিত: ${selected.size}টি পণ্য"
     }
    })
   }
   var page:Dialog?=null
   if(products.size==100){
    content.addView(MaterialButton(this).apply{
     text="পরের ১০০টি পণ্য"
     setOnClickListener{
      runTask("পরের ১০০টি পণ্য লোড হচ্ছে…","পণ্য লোড হয়নি"){
       val next=repo.products(offset=offset+100,limit=100)
       if(next.isEmpty())toast("আর কোনো পণ্য নেই",true)else{page?.dismiss();showPage(offset+100,next)}
      }
     }
    },margin(0,dp(14),0,0))
   }
   page=pageDialog("পণ্য নির্বাচন",content,"ক্যাটালগ তৈরি",onPrimary={
    if(selected.isEmpty()){toast("অন্তত একটি পণ্য নির্বাচন করুন",true);return@pageDialog false}
    val chosen=selected.values.toList()
    runTask("ক্যাটালগ তৈরি হচ্ছে…","ক্যাটালগ তৈরি হয়নি"){
     repo.create(title,desc,mode,template,chosen)
     toast("ক্যাটালগ তৈরি হয়েছে")
     data=repo.catalogs();render()
    }
    true
   })
  }
  showPage(0,firstPage)
 }
 private fun exportPdf(c:StudioCatalog){runTask("PDF-এর পণ্য লোড হচ্ছে…","PDF তৈরি হয়নি"){
  val items=repo.items(c.id);require(items.isNotEmpty()){"ক্যাটালগে কোনো পণ্য নেই"}
  updateLoading("পণ্যের ছবি প্রস্তুত হচ্ছে…")
  prefetchProductImages(items);val doc=PdfDocument()
  try{
   val heading=Paint(3).apply{color=navy;textSize=22f;typeface=Typeface.DEFAULT_BOLD}
   val body=Paint(3).apply{color=0xFF26364B.toInt();textSize=11f}
   val chunks=items.chunked(4)
   chunks.forEachIndexed{pageIndex,chunk->
    updateLoading("PDF পেজ তৈরি হচ্ছে "+(pageIndex+1)+"/"+chunks.size+"…")
    val photos=loadProductBitmaps(chunk)
    try{withContext(Dispatchers.Default){
     val pageNo=pageIndex+1
     val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,pageNo).create());page.canvas.drawColor(-1)
     page.canvas.drawText("MM BAZAAR",38f,42f,body);page.canvas.drawText(c.title.take(42),38f,78f,heading)
     chunk.forEachIndexed{slot,item->
      val snap=item.snapshot;val x=40f+(slot%2)*270f;val y=140f+(slot/2)*330f
      val photo=photos[snap.v("image_url")]
      if(photo!=null)page.canvas.drawBitmap(photo,null,RectF(x,y,x+235f,y+205f),Paint(3))
      else page.canvas.drawRoundRect(x,y,x+235f,y+205f,12f,12f,Paint(3).apply{color=0xFFF0F2F5.toInt()})
      page.canvas.drawText(snap.v("title").take(27),x,y+232f,body)
      if(c.showPrices)page.canvas.drawText("৳"+snap.v("price"),x,y+260f,body)
      if(c.showDescriptions)page.canvas.drawText(snap.v("description").take(34),x,y+286f,body)
     }
     page.canvas.drawText("Page $pageNo",500f,820f,body);doc.finishPage(page)
    }}finally{photos.values.forEach{if(!it.isRecycled)it.recycle()}}
   }
   val file=File(cacheDir,"catalog_${c.id.take(8)}.pdf")
   withContext(Dispatchers.IO){FileOutputStream(file).use{doc.writeTo(it)}}
   require(file.exists()&&file.length()>0){"PDF ফাইল তৈরি হয়নি"}
   repo.logExport(c.id,"pdf",file.name);share(file,"application/pdf",c.title)
  }finally{doc.close();withContext(Dispatchers.IO){pruneImageCache()}}
 }};
 private fun exportCsv(c:StudioCatalog){runTask("CSV তৈরি হচ্ছে…","CSV তৈরি হয়নি"){
  val items=repo.items(c.id);val business=if(c.mode=="business")repo.businessValues(c.id)else emptyMap()
  val file=File(cacheDir,"catalog_${c.id.take(8)}.csv")
  withContext(Dispatchers.IO){FileOutputStream(file).bufferedWriter(Charsets.UTF_8).use{out->
   out.write("\uFEFF");out.appendLine((if(c.mode=="business")listOf("Product","Selling Price","Purchase Price","Stock","Product ID")else listOf("Product","Price","Old Price","Description","Product ID")).joinToString(","){quote(it)})
   items.forEach{item->val r=item.snapshot;val b=business[item.productId]?:("0" to "0");val fields=if(c.mode=="business")listOf(r.v("title"),r.v("price"),b.first,b.second,item.productId)else listOf(r.v("title"),r.v("price"),r.v("old_price"),r.v("description"),item.productId);out.appendLine(fields.joinToString(","){quote(it)})}
  }};require(file.exists()&&file.length()>0){"CSV ফাইল তৈরি হয়নি"};repo.logExport(c.id,"csv",file.name);share(file,"text/csv",c.title)
  }
 }
 private fun share(file:File,mime:String,title:String){val uri:Uri=FileProvider.getUriForFile(this,"$packageName.fileprovider",file);startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type=mime;putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_SUBJECT,title);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"ক্যাটালগ শেয়ার করুন"))}

 private fun editCatalog(c:StudioCatalog){
  val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(18),dp(18),dp(24))}
  val title=EditText(this).apply{setText(c.title);hint="ক্যাটালগের নাম";setSingleLine(true)}
  val desc=EditText(this).apply{setText(c.description);hint="বিবরণ";minLines=3}
  val templates=listOf("premium_gold","modern_minimal","fashion_collection","wholesale","simple_list")
  val spinner=Spinner(this).apply{adapter=ArrayAdapter(this@CatalogStudioActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Premium Gold","Modern Minimal","Fashion Collection","Wholesale","Simple List"));setSelection(templates.indexOf(c.template).coerceAtLeast(0))}
  val showPrice=CheckBox(this).apply{text="দাম দেখান";isChecked=c.showPrices}
  val showStock=CheckBox(this).apply{text="স্টক দেখান";isChecked=c.showStock}
  val showSku=CheckBox(this).apply{text="SKU দেখান";isChecked=c.showSku}
  val showDesc=CheckBox(this).apply{text="বিবরণ দেখান";isChecked=c.showDescriptions}
  val showWa=CheckBox(this).apply{text="WhatsApp বাটন দেখান";isChecked=c.showWhatsapp}
  val wa=EditText(this).apply{setText(c.whatsappPhone);hint="WhatsApp নম্বর";inputType=3}
  val contact=EditText(this).apply{setText(c.contactName);hint="যোগাযোগের নাম"}
  val phone=EditText(this).apply{setText(c.contactPhone);hint="ফোন নম্বর";inputType=3}
  val website=EditText(this).apply{setText(c.contactWebsite);hint="ওয়েবসাইট";inputType=17}
  form.addView(TextView(this).apply{text="ক্যাটালগের নাম";setTextColor(navy);textSize=13f});form.addView(title,margin(0,4,0,14))
  form.addView(TextView(this).apply{text="বিবরণ";setTextColor(navy);textSize=13f});form.addView(desc,margin(0,4,0,14))
  form.addView(TextView(this).apply{text="ডিজাইন টেমপ্লেট";setTextColor(navy);textSize=13f});form.addView(spinner,margin(0,4,0,14))
  if(c.mode=="marketing"){
   form.addView(TextView(this).apply{text="ক্যাটালগে কী দেখাবেন";textSize=16f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)})
   listOf(showPrice,showStock,showSku,showDesc,showWa).forEach{form.addView(it)}
   form.addView(TextView(this).apply{text="যোগাযোগের তথ্য";textSize=16f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy);setPadding(0,dp(14),0,dp(6))})
   listOf(wa,contact,phone,website).forEach{form.addView(it,margin(0,4,0,8))}
  }else{
   form.addView(TextView(this).apply{text="Business Catalog-এর ক্রয়মূল্য, স্টক ও SKU পাবলিক পেজে প্রকাশ করা হবে না।";setTextColor(0xFF64748B.toInt());setPadding(0,dp(12),0,0)})
  }
  pageDialog("ক্যাটালগ সম্পাদনা",form,"সংরক্ষণ",onPrimary={
   if(title.text.toString().isBlank()){title.error="নাম লিখুন";return@pageDialog false}
   runTask("ক্যাটালগ সংরক্ষণ হচ্ছে…","আপডেট হয়নি"){
    repo.updateCatalog(c,title.text.toString(),desc.text.toString(),templates[spinner.selectedItemPosition],
     c.mode=="marketing"&&showPrice.isChecked,c.mode=="marketing"&&showStock.isChecked,c.mode=="marketing"&&showSku.isChecked,
     showDesc.isChecked,showWa.isChecked,wa.text.toString(),contact.text.toString(),phone.text.toString(),website.text.toString())
    toast("ক্যাটালগ আপডেট হয়েছে")
    data=repo.catalogs();render()
   }
   true
  })
 }
 private fun previewCatalog(c:StudioCatalog){
  runTask("প্রিভিউ লোড হচ্ছে…","প্রিভিউ লোড হয়নি"){
   val items=repo.items(c.id)
   val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(16),dp(16),dp(24))}
   body.addView(TextView(this).apply{text=c.title;textSize=24f;typeface=Typeface.DEFAULT_BOLD;setTextColor(templateAccent(c.template))})
   if(c.description.isNotBlank())body.addView(TextView(this).apply{text=c.description;textSize=14f;setTextColor(0xFF64748B.toInt());setPadding(0,dp(6),0,dp(14))})
   items.forEachIndexed{index,item->
    val card=MaterialCardView(this).apply{radius=dp(14).toFloat();cardElevation=dp(1).toFloat();setCardBackgroundColor(-1)}
    val line=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(12),dp(14),dp(12))}
    line.addView(TextView(this).apply{text=(index+1).toString()+". "+item.snapshot.v("title");textSize=16f;typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)})
    if(c.showPrices)line.addView(TextView(this).apply{text="৳"+item.snapshot.v("price");setTextColor(0xFF168253.toInt())})
    if(c.showDescriptions&&item.snapshot.v("description").isNotBlank())line.addView(TextView(this).apply{text=item.snapshot.v("description");textSize=12f;setTextColor(0xFF64748B.toInt())})
    card.addView(line);body.addView(card,margin(0,0,0,dp(8)))
   }
   pageDialog("লাইভ প্রিভিউ • "+c.template.replace('_',' '),body)
  }
 }
 private fun showExportHistory(c:StudioCatalog){
  runTask("Export History লোড হচ্ছে…","History লোড হয়নি"){
   val rows=repo.exports(c.id)
   val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(16),dp(16),dp(24))}
   if(rows.isEmpty())body.addView(TextView(this).apply{text="এখনো কোনো export history নেই।";setTextColor(0xFF64748B.toInt())})
   rows.forEach{row->
    val card=MaterialCardView(this).apply{radius=dp(12).toFloat();cardElevation=dp(1).toFloat();setCardBackgroundColor(-1)}
    val info=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(12),dp(14),dp(12))}
    info.addView(TextView(this@CatalogStudioActivity).apply{text=row.format.uppercase()+" • "+row.status.uppercase();typeface=Typeface.DEFAULT_BOLD;setTextColor(navy)})
    info.addView(TextView(this@CatalogStudioActivity).apply{text=row.fileUri+"\n"+row.createdAt;textSize=12f;setTextColor(0xFF64748B.toInt())})
    card.addView(info);body.addView(card,margin(0,0,0,dp(8)))
   }
   pageDialog("Export History",body)
  }
 }
 private fun templateAccent(template:String):Int=when(template){
  "modern_minimal"->0xFF2563EB.toInt()
  "fashion_collection"->0xFFDB2777.toInt()
  "wholesale"->0xFF0F766E.toInt()
  "simple_list"->0xFF64748B.toInt()
  else->0xFFD4AF63.toInt()
 }
 private fun imageCacheFile(url:String):File{
  val key=MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString(""){"%02x".format(it)}
  return File(File(cacheDir,"catalog_image_cache").apply{mkdirs()},"$key.img")
 }
 private suspend fun prefetchProductImages(items:List<StudioItem>)=coroutineScope{
  val urls=items.map{it.snapshot.v("image_url")}.filter{it.startsWith("https://")}.distinct()
  val gate=Semaphore(4);val completed=AtomicInteger(0)
  urls.map{url->async(Dispatchers.IO){gate.withPermit{
   try{runCatching{
    val cached=imageCacheFile(url)
    if(cached.exists()&&cached.length()>0)return@runCatching
    val connection=(URL(url).openConnection() as HttpURLConnection).apply{
     connectTimeout=5000;readTimeout=7000;instanceFollowRedirects=true
     setRequestProperty("User-Agent","MMBazaar-CatalogStudio/1.0")
    }
    try{
     connection.connect()
     if(connection.responseCode !in 200..299||connection.contentLengthLong>8L*1024*1024)return@runCatching
     val bytes=connection.inputStream.use{input->
      val output=ByteArrayOutputStream();val buffer=ByteArray(8192);var total=0
      while(true){val count=input.read(buffer);if(count<0)break;total+=count
       if(total>8*1024*1024)return@use ByteArray(0)
       output.write(buffer,0,count)
      };output.toByteArray()
     }
     if(bytes.isNotEmpty())cached.writeBytes(bytes)
    }finally{connection.disconnect()}
   }}finally{updateLoading("ছবি ডাউনলোড হচ্ছে "+completed.incrementAndGet()+"/"+urls.size+"…")}
  }}}.awaitAll()
 }
 private fun pruneImageCache(){
  val directory=File(cacheDir,"catalog_image_cache")
  val files=directory.listFiles()?.filter{it.isFile}?.sortedBy{it.lastModified()}?:return
  var total=files.sumOf{it.length()}
  for(file in files){if(total<=120L*1024*1024)break;val size=file.length();if(file.delete())total-=size}
 }
 private suspend fun loadProductBitmaps(items:List<StudioItem>):Map<String,Bitmap> = coroutineScope{
  val urls=items.map{it.snapshot.v("image_url")}.filter{it.startsWith("https://")}.distinct()
  val gate=Semaphore(4)
  urls.map{url->async(Dispatchers.IO){gate.withPermit{
   url to runCatching{
    val bytes=imageCacheFile(url).takeIf{it.exists()&&it.length()>0}?.readBytes()?:return@runCatching null
    val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
    if(bounds.outWidth<=0||bounds.outHeight<=0)return@runCatching null
    var sample=1
    while(bounds.outWidth/sample>1400||bounds.outHeight/sample>1400)sample*=2
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.RGB_565})
   }.getOrNull()
  }}}.awaitAll().filter{it.second!=null}.associate{it.first to it.second!!}
 }
 private fun exportImages(c:StudioCatalog,format:String){
  runTask(if(format=="png")"PNG প্রস্তুত হচ্ছে…" else "JPG প্রস্তুত হচ্ছে…","Image export হয়নি"){
   val items=repo.items(c.id);require(items.isNotEmpty()){"ক্যাটালগে কোনো পণ্য নেই"}
   updateLoading("পণ্যের ছবি ডাউনলোড হচ্ছে…")
   prefetchProductImages(items)
   val chunks=items.chunked(4);val files=ArrayList<File>(chunks.size)
   chunks.forEachIndexed{pageIndex,chunk->
     updateLoading((if(format=="png")"PNG" else "JPG")+" তৈরি হচ্ছে "+(pageIndex+1)+"/"+chunks.size+"…")
     val photos=loadProductBitmaps(chunk)
     try{
     val bitmap=withContext(Dispatchers.Default){
      val image=Bitmap.createBitmap(1080,1350,Bitmap.Config.RGB_565)
      val canvas=Canvas(image);canvas.drawColor(-1)
      val title=Paint(3).apply{color=navy;textSize=42f;typeface=Typeface.DEFAULT_BOLD}
      val text=Paint(3).apply{color=0xFF26364B.toInt();textSize=28f}
      val muted=Paint(3).apply{color=0xFF64748B.toInt();textSize=22f}
      val accent=Paint(3).apply{color=templateAccent(c.template)}
      canvas.drawRect(0f,0f,1080f,16f,accent);canvas.drawText(c.title.take(34),48f,78f,title)
      canvas.drawText("MM BAZAAR  •  "+(pageIndex+1)+"/"+chunks.size,48f,118f,muted)
      chunk.forEachIndexed{idx,item->
       val x=48f+(idx%2)*510f;val y=160f+(idx/2)*560f
       val photo=photos[item.snapshot.v("image_url")]
       if(photo!=null)canvas.drawBitmap(photo,null,RectF(x,y,x+470f,y+390f),Paint(3))
       else{canvas.drawRoundRect(x,y,x+470f,y+390f,18f,18f,Paint(3).apply{color=0xFFF0F2F5.toInt()});canvas.drawText("MM BAZAAR",x+145f,y+205f,muted)}
       canvas.drawText(item.snapshot.v("title").take(30),x,y+430f,text)
       if(c.showPrices)canvas.drawText("৳"+item.snapshot.v("price"),x,y+475f,muted)
       if(c.showDescriptions)canvas.drawText(item.snapshot.v("description").take(42),x,y+515f,muted)
      }
      image
     }
     val file=File(cacheDir,"catalog_"+c.id.take(8)+"_"+(pageIndex+1)+"."+format)
     try{
      val ok=withContext(Dispatchers.IO){FileOutputStream(file).use{out->
       bitmap.compress(if(format=="png")Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,if(format=="png")100 else 88,out)
      }}
      require(ok&&file.exists()&&file.length()>0){"পৃষ্ঠা "+(pageIndex+1)+" ফাইল সেভ হয়নি"}
      files.add(file)
     }finally{bitmap.recycle()}
     }finally{photos.values.forEach{if(!it.isRecycled)it.recycle()}}
    }
    withContext(Dispatchers.IO){pruneImageCache()}
    repo.logExport(c.id,format,files.joinToString(";"){it.name})
    val uris=ArrayList(files.map{FileProvider.getUriForFile(this@CatalogStudioActivity,"$packageName.fileprovider",it)})
    val mime=if(format=="png")"image/png" else "image/jpeg"
    val intent=if(uris.size==1)Intent(Intent.ACTION_SEND).apply{type=mime;putExtra(Intent.EXTRA_STREAM,uris.first())}
     else Intent(Intent.ACTION_SEND_MULTIPLE).apply{type=mime;putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris)}
    intent.putExtra(Intent.EXTRA_SUBJECT,c.title);intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(intent,"ক্যাটালগ শেয়ার করুন"))
  }
 }
 private fun exportXlsx(c:StudioCatalog){
  runTask("XLSX তৈরি হচ্ছে…","XLSX তৈরি হয়নি"){
   val items=repo.items(c.id);val business=if(c.mode=="business")repo.businessValues(c.id)else emptyMap();val rows=mutableListOf<List<String>>()
   rows.add(if(c.mode=="business")listOf("Product","Selling Price","Purchase Price","Stock","SKU","Product ID") else listOf("Product","Price","Old Price","Description","Product ID"))
   items.forEach{item->
    val r=item.snapshot;val b=business[item.productId]?:("0" to "0")
    rows.add(if(c.mode=="business")listOf(r.v("title"),r.v("price"),b.first,b.second,"MM-"+item.productId.takeLast(8).uppercase(),item.productId)
     else listOf(r.v("title"),r.v("price"),r.v("old_price"),r.v("description"),item.productId))
   }
   val file=File(cacheDir,"catalog_"+c.id.take(8)+".xlsx")
   withContext(Dispatchers.IO){ZipOutputStream(FileOutputStream(file)).use{zip->
    fun entry(name:String,value:String){zip.putNextEntry(ZipEntry(name));zip.write(value.toByteArray(Charsets.UTF_8));zip.closeEntry()}
    entry("[Content_Types].xml","""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""")
    entry("_rels/.rels","""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
    entry("xl/workbook.xml","""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Catalog" sheetId="1" r:id="rId1"/></sheets></workbook>""")
    entry("xl/_rels/workbook.xml.rels","""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""")
    val sheet=buildString{
     append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
     rows.forEachIndexed{ri,row->append("<row r=\""+(ri+1)+"\">");row.forEachIndexed{ci,value->
      var n=ci;var col=""
      do{col=('A'.code+n%26).toChar()+col;n=n/26-1}while(n>=0)
      append("<c r=\""+col+(ri+1)+"\" t=\"inlineStr\"><is><t xml:space=\"preserve\">"+xml(value)+"</t></is></c>")
     };append("</row>")}
     append("</sheetData></worksheet>")
    }
    entry("xl/worksheets/sheet1.xml",sheet)
   }}
   require(file.exists()&&file.length()>0){"XLSX ফাইল তৈরি হয়নি"}
   repo.logExport(c.id,"xlsx",file.name)
   share(file,"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",c.title)
  }
 }
 private fun xml(value:String)=value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;")


 private fun editBusinessItems(c:StudioCatalog){
  runTask("Business Items লোড হচ্ছে…","Items লোড হয়নি"){
   val items=repo.businessItems(c.id)
   val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(16),dp(16),dp(24))}
   if(items.isEmpty())body.addView(TextView(this).apply{text="এই Business Catalog-এ কোনো item নেই";setTextColor(0xFF64748B.toInt())})
   items.forEach{item->
    val button=MaterialButton(this).apply{text=item.sku+" • Stock "+item.stock;isAllCaps=false;setOnClickListener{editBusinessItem(c,item)}}
    body.addView(button,margin(0,0,0,dp(8)))
   }
   pageDialog("Business Items",body)
  }
 }
 private fun editBusinessItem(c:StudioCatalog,item:StudioBusinessItem){
  val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(18),dp(18),dp(24))}
  fun input(value:String,hintText:String,inputTypeValue:Int=android.text.InputType.TYPE_CLASS_TEXT)=EditText(this).apply{setText(value);hint=hintText;setSingleLine(true);inputType=inputTypeValue}
  val sku=input(item.sku,"SKU")
  val purchase=input(item.purchasePrice,"ক্রয়মূল্য",android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
  val selling=input(item.sellingPrice,"বিক্রয়মূল্য",android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
  val stock=input(item.stock,"স্টক",android.text.InputType.TYPE_CLASS_NUMBER)
  val supplier=input(item.supplierId,"Supplier ID")
  val note=EditText(this).apply{setText(item.note);hint="Internal note";minLines=3}
  form.addView(TextView(this).apply{text="SKU";setTextColor(navy)});form.addView(sku,margin(0,4,0,12))
  form.addView(TextView(this).apply{text="ক্রয়মূল্য";setTextColor(navy)});form.addView(purchase,margin(0,4,0,12))
  form.addView(TextView(this).apply{text="বিক্রয়মূল্য";setTextColor(navy)});form.addView(selling,margin(0,4,0,12))
  form.addView(TextView(this).apply{text="স্টক";setTextColor(navy)});form.addView(stock,margin(0,4,0,12))
  form.addView(TextView(this).apply{text="Supplier ID";setTextColor(navy)});form.addView(supplier,margin(0,4,0,12))
  form.addView(TextView(this).apply{text="Internal Note";setTextColor(navy)});form.addView(note,margin(0,4,0,12))
  pageDialog("Business Item Edit",form,"সংরক্ষণ",onPrimary={
   runTask("Business Item সংরক্ষণ হচ্ছে…","আপডেট হয়নি"){
    repo.updateBusinessItem(c.id,item,sku.text.toString(),purchase.text.toString(),selling.text.toString(),stock.text.toString(),supplier.text.toString(),note.text.toString())
    toast("Business item আপডেট হয়েছে")
   }
   true
  })
 }
 private fun action(t:String,click:()->Unit)=MaterialButton(this).apply{
  text=t;textSize=11f;isAllCaps=false;minHeight=dp(42);insetTop=0;insetBottom=0
  setPadding(dp(4),0,dp(4),0);cornerRadius=dp(10);setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFEAF0F8.toInt()))
  setTextColor(navy);setOnClickListener{click()}
 }
 private fun toast(t:String,e:Boolean=false)=Toast.makeText(this,t,if(e)Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun margin(l:Int,t:Int,r:Int,b:Int)=LinearLayout.LayoutParams(-1,-2).apply{setMargins(dp(l),dp(t),dp(r),dp(b))}
 private fun weight()=LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)}
}
private fun JsonObject.v(k:String)=this[k]?.jsonPrimitive?.contentOrNull.orEmpty()
private fun quote(s:String)="\"" + s.replace("\"","\"\"") + "\""
