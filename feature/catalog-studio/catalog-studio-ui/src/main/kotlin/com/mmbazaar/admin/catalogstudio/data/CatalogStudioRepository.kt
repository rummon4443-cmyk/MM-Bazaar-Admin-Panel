package com.mmbazaar.admin.catalogstudio.data

import com.mmbazaar.admin.data.remote.SupabaseClient
import kotlinx.serialization.json.*
import java.util.UUID

data class StudioProduct(val id:String,val title:String,val price:Double,val oldPrice:Double,val purchasePrice:Double,val stock:Int,val imageUrl:String,val description:String,val supplierId:String)
data class StudioCatalog(val id:String,val title:String,val description:String,val mode:String,val template:String,val status:String,val slug:String)
data class StudioItem(val productId:String,val snapshot:JsonObject)

class CatalogStudioRepository(private val client:SupabaseClient) {
 private val json=client.json
 suspend fun products():List<StudioProduct>{
  val all=mutableListOf<JsonObject>();var offset=0
  while(true){
   val page=json.parseToJsonElement(client.get("products?select=id,title,price,old_price,purchase_price,stock,image_url,description,supplier_id&is_active=eq.true&order=title.asc","$offset-${offset+499}")).jsonArray.map{it.jsonObject}
   all.addAll(page);offset+=page.size;if(page.size<500)break
  }
  return all.map{r->StudioProduct(r.s("id"),r.s("title"),r.n("price"),r.n("old_price"),r.n("purchase_price"),r.i("stock"),r.s("image_url"),r.s("description"),r.s("supplier_id"))}
 }
 suspend fun catalogs():List<StudioCatalog> = json.parseToJsonElement(client.get("catalog_studio_catalogs?select=id,title,description,mode,template,status,public_slug&order=updated_at.desc")).jsonArray.map{
  val r=it.jsonObject;StudioCatalog(r.s("id"),r.s("title"),r.s("description"),r.s("mode"),r.s("template"),r.s("status"),r.s("public_slug"))
 }
 suspend fun create(title:String,desc:String,mode:String,template:String,products:List<StudioProduct>){
  require(title.isNotBlank()&&products.isNotEmpty()){ "ক্যাটালগের নাম ও অন্তত একটি পণ্য নির্বাচন করুন" }
  val row=json.parseToJsonElement(client.post("catalog_studio_catalogs",buildJsonObject{put("title",title);put("description",desc);put("mode",mode);put("template",template)}.toString())).jsonArray.first().jsonObject
  val id=row.s("id")
  val items=buildJsonArray{products.forEachIndexed{index,p->add(buildJsonObject{
   put("catalog_id",id);put("product_id",p.id);put("sort_order",index)
   put("product_snapshot",buildJsonObject{put("id",p.id);put("title",p.title);put("price",p.price);put("old_price",p.oldPrice);put("image_url",p.imageUrl);put("description",p.description)})
  })}}
  client.post("catalog_studio_items",items.toString(),returnRepresentation=false)
  if(mode=="business"){
   val internal=buildJsonArray{products.forEach{p->add(buildJsonObject{
    put("catalog_id",id);put("product_id",p.id);put("sku","MM-${p.id.takeLast(8).uppercase()}")
    put("purchase_price",p.purchasePrice);put("selling_price",p.price);put("stock",p.stock);put("supplier_id",p.supplierId)
   })}}
   client.post("catalog_studio_business_items",internal.toString(),returnRepresentation=false)
  }
 }
 suspend fun items(id:String)=json.parseToJsonElement(client.get("catalog_studio_items?select=product_id,product_snapshot&catalog_id=eq.$id&order=sort_order.asc")).jsonArray.map{
  val r=it.jsonObject;StudioItem(r.s("product_id"),r["product_snapshot"]?.jsonObject?:buildJsonObject{})
 }
 suspend fun business(id:String,pid:String):Pair<String,String>{
  val r=json.parseToJsonElement(client.get("catalog_studio_business_items?select=purchase_price,stock&catalog_id=eq.$id&product_id=eq.$pid")).jsonArray.firstOrNull()?.jsonObject?:return "0" to "0"
  return r.s("purchase_price") to r.s("stock")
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
  val row=json.parseToJsonElement(client.post("catalog_studio_catalogs",buildJsonObject{put("title",c.title+" (Copy)");put("description",c.description);put("mode",c.mode);put("template",c.template)}.toString())).jsonArray.first().jsonObject
  val id=row.s("id")
  if(old.isNotEmpty()){
   val copies=buildJsonArray{old.forEachIndexed{n,it->add(buildJsonObject{put("catalog_id",id);put("product_id",it.productId);put("sort_order",n);put("product_snapshot",it.snapshot)})}}
   client.post("catalog_studio_items",copies.toString(),returnRepresentation=false)
  }
 }
 suspend fun logExport(id:String,format:String,file:String)=client.post("catalog_studio_exports",buildJsonObject{put("catalog_id",id);put("format",format);put("status","completed");put("file_uri",file)}.toString(),returnRepresentation=false)
}
private fun JsonObject.s(k:String)=this[k]?.jsonPrimitive?.contentOrNull.orEmpty()
private fun JsonObject.n(k:String)=this[k]?.jsonPrimitive?.doubleOrNull?:0.0
private fun JsonObject.i(k:String)=this[k]?.jsonPrimitive?.intOrNull?:0
