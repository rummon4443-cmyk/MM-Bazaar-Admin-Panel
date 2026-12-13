package com.mmbazaar.admin.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.remote.RealtimeTableEvents
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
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
    private val repository: OperationsRepository =
        (app as? FeatureRepositoryOwner)?.operationsRepository
            ?: error("Application must provide OperationsRepository")

    private val _activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activityLogs: StateFlow<List<ActivityLog>> = _activityLogs.asStateFlow()

    private var loaded = false

    init {
        viewModelScope.launch {
            RealtimeTableEvents.events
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
        try {
            _activityLogs.value = repository.fetchLogs()
            loaded = true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the last successful snapshot, matching the dashboard's prior best-effort refresh.
        }
    }
}
