package com.mmbazaar.admin.data.marketing

import com.mmbazaar.admin.data.model.AdCampaign
import com.mmbazaar.admin.data.model.Banner
import com.mmbazaar.admin.data.model.BundleOffer
import com.mmbazaar.admin.data.model.Coupon
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.GlobalSettings
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.domain.settings.SettingsRepository
import com.mmbazaar.admin.data.model.Product
import com.mmbazaar.admin.data.model.GlobalSettings
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonObject

/** Marketing-owned Supabase access preserving the former AdminRepository contract. */
class SupabaseMarketingRepository(
    private val client: SupabaseClient,
    private val catalogRepository: CatalogRepository,
    private val settingsRepository: SettingsRepository
) : MarketingRepository {
    private val json = client.json

    private suspend inline fun <reified T> fetchAllRows(path: String): List<T> {
        val pageSize = 500
        val all = mutableListOf<T>()
        var offset = 0
        while (true) {
            val raw = client.get(path, "$offset-${offset + pageSize - 1}")
            val page = json.decodeFromString<List<T>>(raw)
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    override fun readCachedProducts(): List<Product> = catalogRepository.readCachedProducts()

    override suspend fun fetchProducts(): List<Product> = catalogRepository.fetchProducts()

    override suspend fun fetchSettings(): GlobalSettings = settingsRepository.fetchSettings().first

    override suspend fun saveSettings(settings: GlobalSettings) = settingsRepository.saveSettings(settings)

    override fun readCachedProducts(): List<Product> = catalogRepository.readCachedProducts()

    override suspend fun fetchProducts(): List<Product> = catalogRepository.fetchProducts()

    override suspend fun fetchSettings(): GlobalSettings = settingsRepository.fetchSettings().first

    override suspend fun saveSettings(settings: GlobalSettings) = settingsRepository.saveSettings(settings)

    override suspend fun fetchBanners(): List<Banner> =
        fetchAllRows("banners?select=*&order=sort_order.asc")

    override suspend fun fetchAds(): List<AdCampaign> =
        fetchAllRows("ads?select=*&order=sort_order.asc,created_at.desc")

    override suspend fun fetchCoupons(): List<Coupon> =
        fetchAllRows("coupons?select=*&order=created_at.desc")

    override suspend fun fetchBundles(): List<BundleOffer> =
        fetchAllRows("bundles?select=*&order=created_at.desc")

    override suspend fun saveBanner(id: String?, payload: JsonObject) {
        if (id == null) client.post("banners", payload.toString())
        else client.patch("banners?id=eq.$id", payload.toString())
    }

    override suspend fun deleteBanner(id: String) {
        client.delete("banners?id=eq.$id")
    }

    override suspend fun saveAd(id: String?, payload: JsonObject) {
        if (id == null) client.post("ads", payload.toString())
        else client.patch("ads?id=eq.$id", payload.toString())
    }

    override suspend fun deleteAd(id: String) {
        client.delete("ads?id=eq.$id")
    }

    override suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) {
        if (id == null) {
            val existing = json.decodeFromString<List<Coupon>>(
                client.get("coupons?select=id&code=eq.$code")
            )
            if (existing.isNotEmpty()) throw Exception("এই কোডে কুপন আগেই আছে")
            client.post("coupons", payload.toString())
        } else {
            client.patch("coupons?id=eq.$id", payload.toString())
        }
    }

    override suspend fun deleteCoupon(id: String) {
        client.delete("coupons?id=eq.$id")
    }

    override suspend fun saveBundle(id: String?, payload: JsonObject) {
        if (id == null) client.post("bundles", payload.toString())
        else client.patch("bundles?id=eq.$id", payload.toString())
    }

    override suspend fun deleteBundle(id: String) {
        client.delete("bundles?id=eq.$id")
    }
}
