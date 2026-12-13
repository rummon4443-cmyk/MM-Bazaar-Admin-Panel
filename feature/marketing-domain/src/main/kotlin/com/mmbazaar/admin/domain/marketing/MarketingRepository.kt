package com.mmbazaar.admin.domain.marketing

import com.mmbazaar.admin.data.model.AdCampaign
import com.mmbazaar.admin.data.model.Banner
import com.mmbazaar.admin.data.model.BundleOffer
import com.mmbazaar.admin.data.model.Coupon
import kotlinx.serialization.json.JsonObject

/** Marketing feature persistence contract. */
interface MarketingRepository {
    suspend fun fetchBanners(): List<Banner>
    suspend fun fetchAds(): List<AdCampaign>
    suspend fun fetchCoupons(): List<Coupon>
    suspend fun fetchBundles(): List<BundleOffer>
    suspend fun saveBanner(id: String?, payload: JsonObject)
    suspend fun deleteBanner(id: String)
    suspend fun saveAd(id: String?, payload: JsonObject)
    suspend fun deleteAd(id: String)
    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject)
    suspend fun deleteCoupon(id: String)
    suspend fun saveBundle(id: String?, payload: JsonObject)
    suspend fun deleteBundle(id: String)
}
