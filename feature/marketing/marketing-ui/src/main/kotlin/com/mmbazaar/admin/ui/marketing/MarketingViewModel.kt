package com.mmbazaar.admin.ui.marketing
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.domain.marketing.MarketingRepository
import com.mmbazaar.admin.domain.marketing.MarketingRepositoryProvider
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.serialization.json.JsonObject

class MarketingViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: MarketingRepository =
        (app as? MarketingRepositoryProvider)?.marketingRepository
            ?: error("Application must provide MarketingRepository")
    private val _banners = MutableStateFlow<List<Banner>>(emptyList())
    val banners: StateFlow<List<Banner>> = _banners.asStateFlow()
    private val _ads = MutableStateFlow<List<AdCampaign>>(emptyList())
    val ads: StateFlow<List<AdCampaign>> = _ads.asStateFlow()
    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()
    private val _bundles = MutableStateFlow<List<BundleOffer>>(emptyList())
    val bundles: StateFlow<List<BundleOffer>> = _bundles.asStateFlow()
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()
    private val hasLoadedProducts = AtomicBoolean(false)
    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = _refreshError.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repository.readCachedProducts() }
            if (!hasLoadedProducts.get() && _products.value.isEmpty() && cached.isNotEmpty()) {
                _products.value = cached
            }
        }
    }
    private val _settings = MutableStateFlow(GlobalSettings())
    val settings: StateFlow<GlobalSettings> = _settings.asStateFlow()
    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 4)
    val toastEvent = _toastEvent.asSharedFlow()

    fun showMsg(message: String, isError: Boolean = false) { _toastEvent.tryEmit(message to isError) }

    fun refresh(): Job = viewModelScope.launch {
        _refreshError.value = null
        coroutineScope {
            val b = async { safeFetch(_banners.value, "ব্যানার") { repository.fetchBanners() } }
            val a = async { safeFetch(_ads.value, "বিজ্ঞাপন") { repository.fetchAds() } }
            val c = async { safeFetch(_coupons.value, "কুপন") { repository.fetchCoupons() } }
            val u = async { safeFetch(_bundles.value, "বান্ডেল") { repository.fetchBundles() } }
            val p = async { safeFetch(_products.value, "প্রোডাক্ট") { repository.fetchProducts().also { hasLoadedProducts.set(true) } } }
            val s = async { safeFetch(_settings.value, "সেটিংস") { repository.fetchSettings() } }
            _banners.value = b.await()
            _ads.value = a.await()
            _coupons.value = c.await()
            _bundles.value = u.await()
            _products.value = p.await()
            _settings.value = s.await()
        }
    }

    private suspend fun <T> safeFetch(current: T, label: String, block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        val message = "$label লোড হয়নি: " + (error.message ?: "অজানা সমস্যা")
        _refreshError.value = listOfNotNull(_refreshError.value, message).joinToString(" • ")
        current
    }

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

    suspend fun saveBanner(id: String?, payload: JsonObject) = repository.saveBanner(id, payload.toString())
    suspend fun deleteBanner(id: String) = repository.deleteBanner(id)
    suspend fun saveAd(id: String?, payload: JsonObject) = repository.saveAd(id, payload.toString())
    suspend fun deleteAd(id: String) = repository.deleteAd(id)
    suspend fun saveCoupon(id: String?, code: String, payload: JsonObject) = repository.saveCoupon(id, code, payload.toString())
    suspend fun deleteCoupon(id: String) = repository.deleteCoupon(id)
    suspend fun saveBundle(id: String?, payload: JsonObject) = repository.saveBundle(id, payload.toString())
    suspend fun deleteBundle(id: String) = repository.deleteBundle(id)
    suspend fun saveHomeOffers(settings: GlobalSettings) {
        repository.saveSettings(settings)
        _settings.value = settings
    }
}
