package com.mmbazaar.admin.domain.marketing

import com.mmbazaar.admin.core.model.AdCampaign
import com.mmbazaar.admin.core.model.Banner
import com.mmbazaar.admin.core.model.BundleOffer
import com.mmbazaar.admin.core.model.Coupon
import com.mmbazaar.admin.core.model.Product
import com.mmbazaar.admin.core.model.GlobalSettings

/** Marketing feature persistence contract. Payloads are serialized only at the outer boundary. */
interface MarketingRepository {
    fun readCachedProducts(): List<Product>
    suspend fun fetchProducts(): List<Product>
    suspend fun fetchSettings(): GlobalSettings
    suspend fun saveSettings(settings: GlobalSettings)
    suspend fun fetchBanners(): List<Banner>
    suspend fun fetchAds(): List<AdCampaign>
    suspend fun fetchCoupons(): List<Coupon>
    suspend fun fetchBundles(): List<BundleOffer>
    suspend fun saveBanner(id: String?, payload: String)
    suspend fun deleteBanner(id: String)
    suspend fun saveAd(id: String?, payload: String)
    suspend fun deleteAd(id: String)
    suspend fun saveCoupon(id: String?, code: String, payload: String)
    suspend fun deleteCoupon(id: String)
    suspend fun saveBundle(id: String?, payload: String)
    suspend fun deleteBundle(id: String)
}
