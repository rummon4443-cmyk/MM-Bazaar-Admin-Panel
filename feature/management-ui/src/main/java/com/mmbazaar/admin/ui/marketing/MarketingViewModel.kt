package com.mmbazaar.admin.ui.marketing
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyMarketingRepository
import com.mmbazaar.admin.data.repository.contracts.MarketingRepository
import kotlinx.serialization.json.JsonObject

class MarketingViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: MarketingRepository = LegacyMarketingRepository(AdminRepository(SupabaseClient(app)))
    suspend fun saveBanner(id: String?, payload: JsonObject) = repository.saveBanner(id, payload)
    suspend fun deleteBanner(id: String) = repository.deleteBanner(id)
    suspend fun saveAd(id: String?, payload: JsonObject) = repository.saveAd(id, payload)
    suspend fun deleteAd(id: String) = repository.deleteAd(id)
    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) = repository.saveCoupon(id, code, payload)
    suspend fun deleteCoupon(id: String) = repository.deleteCoupon(id)
    suspend fun saveBundle(id: String?, payload: JsonObject) = repository.saveBundle(id, payload)
    suspend fun deleteBundle(id: String) = repository.deleteBundle(id)
}
