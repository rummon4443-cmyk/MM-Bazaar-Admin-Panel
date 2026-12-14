package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.domain.dashboard.DashboardRepository
import com.mmbazaar.admin.domain.dashboard.DashboardRepositoryProvider
import com.mmbazaar.admin.domain.dashboard.DashboardRealtimeEventsProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Dashboard-owned paged state for the recent activity widget. */
class DashboardActivityLogViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: DashboardRepository =
        (app as? DashboardRepositoryProvider)?.dashboardRepository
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

    private var loaded = false
    private var offset = 0
    private var pageJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            refreshEvents.filter { it == "activity_logs" }.collectLatest {
                delay(200)
                refreshActivityLogs()
            }
        }
    }

    suspend fun ensureActivityLogsLoaded() {
        if (!loaded) refreshActivityLogs()
    }

    suspend fun refreshActivityLogs() {
        pageJob?.cancel()
        pageJob = null
        _isLoading.value = true
        _error.value = null
        _hasMore.value = false
        _isLoadingMore.value = false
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
        }
    }

    fun loadMoreActivityLogs() {
        if (_isLoadingMore.value || !_hasMore.value) return
        viewModelScope.launch {
            _isLoadingMore.value = true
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
            }
        }.also { pageJob = it }
    }

    companion object {
        private const val PAGE_SIZE = 10
    }
}
