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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Dashboard-owned presentation state for the recent activity widget. */
class DashboardActivityLogViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: DashboardRepository =
        (app as? DashboardRepositoryProvider)?.dashboardRepository
            ?: error("Application must provide DashboardRepository")
    private val refreshEvents = (app as? DashboardRealtimeEventsProvider)?.dashboardRealtimeEvents?.events
        ?: error("Application must provide DashboardRealtimeEvents")

    private val _activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activityLogs: StateFlow<List<ActivityLog>> = _activityLogs.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var loaded = false

    init {
        viewModelScope.launch {
            refreshEvents
                .filter { it == "activity_logs" }
                .collectLatest {
                    delay(200)
                    refreshActivityLogs()
                }
        }
    }

    suspend fun ensureActivityLogsLoaded() {
        if (!loaded) refreshActivityLogs()
    }

    suspend fun refreshActivityLogs() {
        _isLoading.value = true
        _error.value = null
        try { _activityLogs.value = repository.fetchActivityLogs(); loaded = true }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (error: Exception) { _error.value = error.message ?: "Activity log load failed" }
        finally { _isLoading.value = false }
    }
}
