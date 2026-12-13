package com.mmbazaar.admin.ui.marketing
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

class MarketingViewModel(app: Application) : AndroidViewModel(app) {
    private val owner = app as? FeatureRepositoryOwner ?: error("Application must provide feature repositories")
    private val repository: MarketingRepository = owner.marketingRepository
    private val catalogRepository = owner.catalogRepository
    private val settingsRepository = owner.settingsRepository
    private val _banners = MutableStateFlow<List<Banner>>(emptyList())
    val banners: StateFlow<List<Banner>> = _banners.asStateFlow()
    private val _ads = MutableStateFlow<List<AdCampaign>>(emptyList())
    val ads: StateFlow<List<AdCampaign>> = _ads.asStateFlow()
    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()
    private val _bundles = MutableStateFlow<List<BundleOffer>>(emptyList())
    val bundles: StateFlow<List<BundleOffer>> = _bundles.asStateFlow()
    private val _products = MutableStateFlow<List<Product>>(catalogRepository.readCachedProducts())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 4)
    val toastEvent = _toastEvent.asSharedFlow()

    fun showMsg(message: String, isError: Boolean = false) { _toastEvent.tryEmit(message to isError) }

    fun refresh(): Job = viewModelScope.launch {
        coroutineScope {
            val b = async { safeFetch(_banners.value) { repository.fetchBanners() } }
            val a = async { safeFetch(_ads.value) { repository.fetchAds() } }
            val c = async { safeFetch(_coupons.value) { repository.fetchCoupons() } }
            val u = async { safeFetch(_bundles.value) { repository.fetchBundles() } }
            val p = async { safeFetch(_products.value) { catalogRepository.fetchProducts() } }
            val s = async { safeFetch(_settings.value) { settingsRepository.fetchSettings().first } }
            _banners.value = b.await()
            _ads.value = a.await()
            _coupons.value = c.await()
            _bundles.value = u.await()
            _products.value = p.await()
            _settings.value = s.await()
        }
    }

    private suspend fun <T> safeFetch(current: T, block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) { current }

    fun runTask(successMessage: String, block: suspend () -> Unit): Job = viewModelScope.launch {
        try {
            block()
            refresh().join()
            showMsg(successMessage)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            showMsg("ব্যর্থ: ${error.message ?: "অজানা সমস্যা"}", true)
        }
    }

    suspend fun saveBanner(id: String?, payload: JsonObject) = repository.saveBanner(id, payload)
    suspend fun deleteBanner(id: String) = repository.deleteBanner(id)
    suspend fun saveAd(id: String?, payload: JsonObject) = repository.saveAd(id, payload)
    suspend fun deleteAd(id: String) = repository.deleteAd(id)
    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) = repository.saveCoupon(id, code, payload)
    suspend fun deleteCoupon(id: String) = repository.deleteCoupon(id)
    suspend fun saveBundle(id: String?, payload: JsonObject) = repository.saveBundle(id, payload)
    suspend fun deleteBundle(id: String) = repository.deleteBundle(id)
    suspend fun saveHomeOffers(settings: GlobalSettings) {
        settingsRepository.saveSettings(settings)
        _settings.value = settings
    }
}
