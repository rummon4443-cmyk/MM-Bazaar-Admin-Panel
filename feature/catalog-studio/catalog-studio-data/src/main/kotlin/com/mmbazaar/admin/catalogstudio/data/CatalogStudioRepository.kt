package com.mmbazaar.admin.catalogstudio.data

import com.mmbazaar.admin.catalogstudio.domain.*

import com.mmbazaar.admin.data.remote.SupabaseClient
import kotlinx.serialization.json.*
import java.util.UUID

data class StudioProduct(val id:String,val title:String,val price:Double,val oldPrice:Double,val purchasePrice:Double,val stock:Int,val imageUrl:String,val description:String,val supplierId:String)
data class StudioCatalog(
 val id:String,val title:String,val description:String,val mode:String,val template:String,val status:String,val slug:String,
 val showPrices:Boolean=true,val showStock:Boolean=false,val showSku:Boolean=false,val showDescriptions:Boolean=true,
 val showWhatsapp:Boolean=true,val whatsappPhone:String="",val contactName:String="",val contactPhone:String="",val contactWebsite:String=""
)
data class StudioItem(val productId:String,val snapshot:JsonObject)
data class StudioExport(val id:String,val format:String,val status:String,val fileUri:String,val createdAt:String)
data class StudioBusinessItem(val productId:String,val sku:String,val purchasePrice:String,val sellingPrice:String,val stock:String,val supplierId:String,val note:String)

class SupabaseCatalogStudioRepository(private val client:SupabaseClient) : CatalogStudioRepository {
 private val json=client.json
 suspend fun products(offset:Int=0,limit:Int=100):List<StudioProduct>{
  require(offset>=0 && limit in 1..200) { "অবৈধ product page request" }
  val end=offset+limit-1
  val page=json.parseToJsonElement(client.get(
   "products?select=id,title,price,old_price,purchase_price,stock,image_url,description,supplier_id&is_active=eq.true&order=title.asc",
   "$offset-$end"
  )).jsonArray
  return page.map{it.jsonObject}.map{r->
   StudioProduct(r.s("id"),r.s("title"),r.n("price"),r.n("old_price"),r.n("purchase_price"),r.i("stock"),r.s("image_url"),r.s("description"),r.s("supplier_id"))
  }
 }
 suspend fun catalogs():List<StudioCatalog> = json.parseToJsonElement(client.get("catalog_studio_catalogs?select=id,title,description,mode,template,status,public_slug,show_prices,show_stock,show_sku,show_descriptions,show_whatsapp,whatsapp_phone,contact_name,contact_phone,contact_website&order=updated_at.desc")).jsonArray.map{
  val r=it.jsonObject
  StudioCatalog(r.s("id"),r.s("title"),r.s("description"),r.s("mode"),r.s("template"),r.s("status"),r.s("public_slug"),
   r.b("show_prices",true),r.b("show_stock"),r.b("show_sku"),r.b("show_descriptions",true),r.b("show_whatsapp",true),
   r.s("whatsapp_phone"),r.s("contact_name"),r.s("contact_phone"),r.s("contact_website"))
 }
 suspend fun create(title:String,desc:String,mode:String,template:String,products:List<StudioProduct>){
  require(title.isNotBlank()&&products.isNotEmpty()){ "ক্যাটালগের নাম ও অন্তত একটি পণ্য নির্বাচন করুন" }
  val row=json.parseToJsonElement(client.post("catalog_studio_catalogs",buildJsonObject{put("title",title);put("description",desc);put("mode",mode);put("template",template)}.toString())).jsonArray.first().jsonObject
  val id=row.s("id")
  products.chunked(100).forEachIndexed{batchIndex,batch->
   val items=buildJsonArray{batch.forEachIndexed{index,p->add(buildJsonObject{
    put("catalog_id",id);put("product_id",p.id);put("sort_order",batchIndex*100+index)
    put("product_snapshot",buildJsonObject{put("id",p.id);put("title",p.title);put("price",p.price);put("old_price",p.oldPrice);put("image_url",p.imageUrl);put("description",p.description);put("stock",p.stock)})
   })}}
   client.post("catalog_studio_items",items.toString(),returnRepresentation=false)
  }
  if(mode=="business")insertBusinessItems(id,products)
 }
 private suspend fun insertBusinessItems(id:String,products:List<StudioProduct>){
  if(products.isEmpty())return
  val rows=buildJsonArray{products.forEach{p->add(buildJsonObject{
   put("catalog_id",id);put("product_id",p.id);put("sku","MM-${p.id.takeLast(8).uppercase()}")
   put("purchase_price",p.purchasePrice);put("selling_price",p.price);put("stock",p.stock);put("supplier_id",p.supplierId)
  })}}
  rows.chunked(100).forEach{batch->client.post("catalog_studio_business_items",buildJsonArray{batch.forEach{add(it)} }.toString(),returnRepresentation=false)}
 }
 suspend fun items(id:String)=json.parseToJsonElement(client.get("catalog_studio_items?select=product_id,product_snapshot&catalog_id=eq.$id&order=sort_order.asc")).jsonArray.map{
  val r=it.jsonObject;StudioItem(r.s("product_id"),r["product_snapshot"]?.jsonObject?:buildJsonObject{})
 }
  suspend fun businessValues(id:String):Map<String,Pair<String,String>> =
  json.parseToJsonElement(client.get("catalog_studio_business_items?select=product_id,purchase_price,stock&catalog_id=eq.$id")).jsonArray.associate{
   val row=it.jsonObject;row.s("product_id") to (row.s("purchase_price") to row.s("stock"))
  }
 suspend fun business(id:String,pid:String):Pair<String,String> = businessValues(id)[pid]?:("0" to "0")
 suspend fun updateCatalog(c:StudioCatalog,title:String,description:String,template:String,showPrices:Boolean,showStock:Boolean,showSku:Boolean,showDescriptions:Boolean,showWhatsapp:Boolean,whatsappPhone:String,contactName:String,contactPhone:String,contactWebsite:String){
  require(title.isNotBlank()){ "ক্যাটালগের নাম লিখুন" }
  require(c.mode=="marketing" || (!showPrices && !showStock && !showSku)){ "Business catalog-এর internal price বা stock public করা যাবে না" }
  client.patch("catalog_studio_catalogs?id=eq.${c.id}",buildJsonObject{
   put("title",title.trim());put("description",description);put("template",template)
   put("show_prices",showPrices);put("show_stock",showStock);put("show_sku",showSku)
   put("show_descriptions",showDescriptions);put("show_whatsapp",showWhatsapp)
   put("whatsapp_phone",whatsappPhone.filter{it.isDigit()||it=='+'})
   put("contact_name",contactName);put("contact_phone",contactPhone);put("contact_website",contactWebsite)
   put("updated_at",java.time.Instant.now().toString())
  }.toString(),returnRepresentation=false)
 }
 suspend fun publish(c:StudioCatalog,on:Boolean){
  require(c.mode=="marketing"){ "Business Catalog অভ্যন্তরীণ ব্যবহারের জন্য" }
  client.patch("catalog_studio_catalogs?id=eq.${c.id}",buildJsonObject{
   put("status",if(on)"published" else "draft")
   put("public_slug",if(on)c.slug.ifBlank{"mmb-${UUID.randomUUID().toString().take(12)}"}else c.slug)
   put("updated_at",java.time.Instant.now().toString())
  }.toString(),returnRepresentation=false)
 }
 suspend fun delete(id:String)=client.delete("catalog_studio_catalogs?id=eq.$id")
 suspend fun duplicate(c:StudioCatalog){
  val old=items(c.id)
  val row=json.parseToJsonElement(client.post("catalog_studio_catalogs",buildJsonObject{
   put("title",c.title+" (Copy)");put("description",c.description);put("mode",c.mode);put("template",c.template)
   put("show_prices",c.showPrices);put("show_stock",c.showStock);put("show_sku",c.showSku);put("show_descriptions",c.showDescriptions)
   put("show_whatsapp",c.showWhatsapp);put("whatsapp_phone",c.whatsappPhone);put("contact_name",c.contactName);put("contact_phone",c.contactPhone);put("contact_website",c.contactWebsite)
  }.toString())).jsonArray.first().jsonObject
  val id=row.s("id")
  if(old.isNotEmpty()){
   old.chunked(100).forEachIndexed{batchIndex,batch->
    val copies=buildJsonArray{batch.forEachIndexed{index,it->add(buildJsonObject{put("catalog_id",id);put("product_id",it.productId);put("sort_order",batchIndex*100+index);put("product_snapshot",it.snapshot)})}}
    client.post("catalog_studio_items",copies.toString(),returnRepresentation=false)
   }
  }
  if(c.mode=="business"){
   val source=json.parseToJsonElement(client.get("catalog_studio_business_items?select=product_id,sku,purchase_price,selling_price,stock,supplier_id,internal_note&catalog_id=eq.${c.id}")).jsonArray
   if(source.isNotEmpty()){
    source.chunked(100).forEach{batch->
     val copies=buildJsonArray{batch.forEach{v->val r=v.jsonObject;add(buildJsonObject{
      put("catalog_id",id);put("product_id",r.s("product_id"));put("sku",r.s("sku"));put("purchase_price",r.n("purchase_price"))
      put("selling_price",r.n("selling_price"));put("stock",r.i("stock"));put("supplier_id",r.s("supplier_id"));put("internal_note",r.s("internal_note"))
     })}}
     client.post("catalog_studio_business_items",copies.toString(),returnRepresentation=false)
    }
   }
  }
 }
 suspend fun businessItems(id:String):List<StudioBusinessItem> = json.parseToJsonElement(client.get("catalog_studio_business_items?select=product_id,sku,purchase_price,selling_price,stock,supplier_id,internal_note&catalog_id=eq.$id&order=product_id.asc")).jsonArray.map{
  val r=it.jsonObject;StudioBusinessItem(r.s("product_id"),r.s("sku"),r.s("purchase_price"),r.s("selling_price"),r.s("stock"),r.s("supplier_id"),r.s("internal_note"))
 }
 suspend fun updateBusinessItem(catalogId:String,item:StudioBusinessItem,sku:String,purchasePrice:String,sellingPrice:String,stock:String,supplierId:String,note:String){
  require(purchasePrice.toDoubleOrNull()!=null&&purchasePrice.toDouble()>=0){"সঠিক ক্রয়মূল্য দিন"}
  require(sellingPrice.toDoubleOrNull()!=null&&sellingPrice.toDouble()>=0){"সঠিক বিক্রয়মূল্য দিন"}
  require(stock.toIntOrNull()!=null&&stock.toInt()>=0){"সঠিক স্টক সংখ্যা দিন"}
  client.patch("catalog_studio_business_items?catalog_id=eq.$catalogId&product_id=eq.${item.productId}",buildJsonObject{
   put("sku",sku.trim());put("purchase_price",purchasePrice.toDouble());put("selling_price",sellingPrice.toDouble())
   put("stock",stock.toInt());put("supplier_id",supplierId.trim().ifBlank{null as String?});put("internal_note",note)
  }.toString(),returnRepresentation=false)
 }
 suspend fun exports(id:String):List<StudioExport> = json.parseToJsonElement(client.get("catalog_studio_exports?select=id,format,status,file_uri,created_at&catalog_id=eq.$id&order=created_at.desc&limit=50")).jsonArray.map{
  val r=it.jsonObject;StudioExport(r.s("id"),r.s("format"),r.s("status"),r.s("file_uri"),r.s("created_at"))
 }
 suspend fun logExport(id:String,format:String,file:String)=client.post("catalog_studio_exports",buildJsonObject{put("catalog_id",id);put("format",format);put("status","completed");put("file_uri",file)}.toString(),returnRepresentation=false)
}
private fun JsonObject.s(k:String)=this[k]?.jsonPrimitive?.contentOrNull.orEmpty()
private fun JsonObject.n(k:String)=this[k]?.jsonPrimitive?.doubleOrNull?:0.0
private fun JsonObject.i(k:String)=this[k]?.jsonPrimitive?.intOrNull?:0
private fun JsonObject.b(k:String,default:Boolean=false)=this[k]?.jsonPrimitive?.booleanOrNull?:default
