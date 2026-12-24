package com.mmbazaar.admin.catalogstudio.domain

data class StudioProduct(val id:String,val title:String,val price:Double,val oldPrice:Double,val purchasePrice:Double,val stock:Int,val imageUrl:String,val description:String,val supplierId:String)
data class StudioCatalog(
 val id:String,val title:String,val description:String,val mode:String,val template:String,val status:String,val slug:String,
 val showPrices:Boolean=true,val showStock:Boolean=false,val showSku:Boolean=false,val showDescriptions:Boolean=true,
 val showWhatsapp:Boolean=true,val whatsappPhone:String="",val contactName:String="",val contactPhone:String="",val contactWebsite:String=""
)
data class StudioProductSnapshot(val id:String,val title:String,val price:Double,val oldPrice:Double,val imageUrl:String,val description:String,val stock:Int)
data class StudioItem(val productId:String,val snapshot:StudioProductSnapshot)
data class StudioExport(val id:String,val format:String,val status:String,val fileUri:String,val createdAt:String)
data class StudioBusinessItem(val productId:String,val sku:String,val purchasePrice:String,val sellingPrice:String,val stock:String,val supplierId:String,val note:String)

/** Feature-owned business contract. Implementations belong to the data layer. */
interface CatalogStudioRepository {
 suspend fun products(offset:Int=0,limit:Int=100):List<StudioProduct>
 suspend fun catalogs():List<StudioCatalog>
 suspend fun create(title:String,desc:String,mode:String,template:String,products:List<StudioProduct>)
 suspend fun items(id:String):List<StudioItem>
 suspend fun businessValues(id:String):Map<String,Pair<String,String>>
 suspend fun business(id:String,pid:String):Pair<String,String>
 suspend fun updateCatalog(c:StudioCatalog,title:String,description:String,template:String,showPrices:Boolean,showStock:Boolean,showSku:Boolean,showDescriptions:Boolean,showWhatsapp:Boolean,whatsappPhone:String,contactName:String,contactPhone:String,contactWebsite:String)
 suspend fun publish(c:StudioCatalog,on:Boolean)
 suspend fun delete(id:String)
 suspend fun duplicate(c:StudioCatalog)
 suspend fun businessItems(id:String):List<StudioBusinessItem>
 suspend fun updateBusinessItem(catalogId:String,item:StudioBusinessItem,sku:String,purchasePrice:String,sellingPrice:String,stock:String,supplierId:String,note:String)
 suspend fun exports(id:String):List<StudioExport>
 suspend fun logExport(id:String,format:String,file:String)
}

interface CatalogStudioRepositoryProvider {
 val catalogStudioRepository: CatalogStudioRepository
}
