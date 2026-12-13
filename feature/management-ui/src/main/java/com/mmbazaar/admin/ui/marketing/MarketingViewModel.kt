package com.mmbazaar.admin.ui.marketing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.serialization.json.JsonObject

/** Marketing commands use the independently composed MarketingRepository. */
class MarketingViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: MarketingRepository =
        (app as? FeatureRepositoryOwner)?.marketingRepository
            ?: error("Application must provide MarketingRepository")

    suspend fun saveBanner(id: String?, payload: JsonObject) = repository.saveBanner(id, payload)
    suspend fun deleteBanner(id: String) = repository.deleteBanner(id)
    suspend fun saveAd(id: String?, payload: JsonObject) = repository.saveAd(id, payload)
    suspend fun deleteAd(id: String) = repository.deleteAd(id)
    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) = repository.saveCoupon(id, code, payload)
    suspend fun deleteCoupon(id: String) = repository.deleteCoupon(id)
    suspend fun saveBundle(id: String?, payload: JsonObject) = repository.saveBundle(id, payload)
    suspend fun deleteBundle(id: String) = repository.deleteBundle(id)
}
