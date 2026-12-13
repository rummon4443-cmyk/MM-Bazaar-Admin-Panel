package com.mmbazaar.admin.ui.marketing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.AdCampaign
import com.mmbazaar.admin.data.model.Banner
import com.mmbazaar.admin.data.model.BundleOffer
import com.mmbazaar.admin.data.model.Coupon
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/** Marketing feature owns its list snapshots, refresh and write commands. */
class MarketingViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: MarketingRepository =
        (app as? FeatureRepositoryOwner)?.marketingRepository
            ?: error("Application must provide MarketingRepository")

    private val _banners = MutableStateFlow<List<Banner>>(emptyList())
    val banners: StateFlow<List<Banner>> = _banners.asStateFlow()

    private val _ads = MutableStateFlow<List<AdCampaign>>(emptyList())
    val ads: StateFlow<List<AdCampaign>> = _ads.asStateFlow()

    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _bundles = MutableStateFlow<List<BundleOffer>>(emptyList())
    val bundles: StateFlow<List<BundleOffer>> = _bundles.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun refresh(): Job = viewModelScope.launch {
        _isRefreshing.value = true
        try {
            coroutineScope {
                val bannersRequest = async { loadOrKeep(_banners.value) { repository.fetchBanners() } }
                val adsRequest = async { loadOrKeep(_ads.value) { repository.fetchAds() } }
                val couponsRequest = async { loadOrKeep(_coupons.value) { repository.fetchCoupons() } }
                val bundlesRequest = async { loadOrKeep(_bundles.value) { repository.fetchBundles() } }
                _banners.value = bannersRequest.await()
                _ads.value = adsRequest.await()
                _coupons.value = couponsRequest.await()
                _bundles.value = bundlesRequest.await()
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private suspend fun <T> loadOrKeep(current: T, load: suspend () -> T): T = try {
        load()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        current
    }

    suspend fun saveBanner(id: String?, payload: JsonObject) {
        repository.saveBanner(id, payload)
        refresh().join()
    }

    suspend fun deleteBanner(id: String) {
        repository.deleteBanner(id)
        refresh().join()
    }

    suspend fun saveAd(id: String?, payload: JsonObject) {
        repository.saveAd(id, payload)
        refresh().join()
    }

    suspend fun deleteAd(id: String) {
        repository.deleteAd(id)
        refresh().join()
    }

    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) {
        repository.saveCoupon(id, code, payload)
        refresh().join()
    }

    suspend fun deleteCoupon(id: String) {
        repository.deleteCoupon(id)
        refresh().join()
    }

    suspend fun saveBundle(id: String?, payload: JsonObject) {
        repository.saveBundle(id, payload)
        refresh().join()
    }

    suspend fun deleteBundle(id: String) {
        repository.deleteBundle(id)
        refresh().join()
    }
}
