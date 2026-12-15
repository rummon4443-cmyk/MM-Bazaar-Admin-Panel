package com.mmbazaar.admin.feature.dashboard.sections.activity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class DashboardActivityUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false
)

/** Owns the Recent Activity section state and its independent server pagination. */
class DashboardActivityViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? DashboardRepositoryProvider)?.dashboardRepository
        ?: error("Application must provide DashboardRepository")
    private val refreshEvents = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activityLogs = _activityLogs.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _hasMore = MutableStateFlow(false)
    val hasMore = _hasMore.asStateFlow()
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore = _isLoadingMore.asStateFlow()
    private val _uiState = MutableStateFlow(DashboardActivityUiState())
    val uiState = _uiState.asStateFlow()

    private var loaded = false
    private var offset = 0
    private val pagingMutex = Mutex()

    init {
        viewModelScope.launch {
            refreshEvents.filter { it == "activity_logs" }.collectLatest {
                delay(200)
                refreshActivityLogs()
            }
        }
    }

    fun bindProgress(isLoading: Boolean, error: String?, hasMore: Boolean, isLoadingMore: Boolean) {
        _uiState.value = DashboardActivityUiState(isLoading, error, hasMore, isLoadingMore)
    }

    suspend fun ensureActivityLogsLoaded() {
        if (!loaded) refreshActivityLogs()
    }

    suspend fun refreshActivityLogs() {
        pagingMutex.withLock {
            _isLoading.value = true
            _error.value = null
            _hasMore.value = false
            _isLoadingMore.value = false
            _uiState.value = DashboardActivityUiState(isLoading = true)
            offset = 0
            try {
                val page = repository.fetchActivityLogsPage(0, PAGE_SIZE + 1)
                val visible = page.take(PAGE_SIZE)
                _activityLogs.value = visible
                offset = visible.size
                _hasMore.value = page.size > PAGE_SIZE
                loaded = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _error.value = error.message ?: "Activity log load failed"
            } finally {
                _isLoading.value = false
                bindProgress(_isLoading.value, _error.value, _hasMore.value, _isLoadingMore.value)
            }
        }
    }

    fun loadMoreActivityLogs() {
        if (_isLoading.value || _isLoadingMore.value || !_hasMore.value) return
        viewModelScope.launch {
            pagingMutex.withLock {
                if (_isLoading.value || _isLoadingMore.value || !_hasMore.value) return@withLock
                _isLoadingMore.value = true
                bindProgress(_isLoading.value, _error.value, _hasMore.value, true)
                try {
                    val page = repository.fetchActivityLogsPage(offset, PAGE_SIZE + 1)
                    val visible = page.take(PAGE_SIZE)
                    _activityLogs.value = _activityLogs.value + visible
                    offset += visible.size
                    _hasMore.value = page.size > PAGE_SIZE
                    _error.value = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    _error.value = error.message ?: "Activity log load failed"
                } finally {
                    _isLoadingMore.value = false
                    bindProgress(_isLoading.value, _error.value, _hasMore.value, false)
                }
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 10
    }
}
