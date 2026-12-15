package com.mmbazaar.admin.ui.operations

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.StaffMember
import com.mmbazaar.admin.domain.operations.OperationsRealtimeEventsProvider
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.domain.operations.OperationsRepositoryProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Staff and activity-history state, queries and commands owned by Operations. */
class OperationsViewModel(app: Application) : AndroidViewModel(app) {
    private val realtimeEvents = (app as? OperationsRealtimeEventsProvider)?.operationsRealtimeEvents
        ?: error("Application must provide OperationsRealtimeEvents")

    private val repository: OperationsRepository =
        (app as? OperationsRepositoryProvider)?.operationsRepository
            ?: error("Application must provide OperationsRepository")

    private val _staff = MutableStateFlow<List<StaffMember>>(emptyList())
    val staff: StateFlow<List<StaffMember>> = _staff.asStateFlow()

    private val _activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activityLogs: StateFlow<List<ActivityLog>> = _activityLogs.asStateFlow()

    private var staffLoaded = false
    private var activityLogsLoaded = false
    private val staffRefreshMutex = Mutex()
    private val activityRefreshMutex = Mutex()

    private val _toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val toastEvent = _toastEvent.asSharedFlow()

    init {
        viewModelScope.launch {
            realtimeEvents.events
                .filter { it == "staff" }
                .collectLatest {
                    delay(200)
                    runCatching { refreshStaff() }.onFailure { error ->
                        _toastEvent.emit(("স্টাফ তথ্য রিফ্রেশ ব্যর্থ: " + (error.message ?: "অজানা সমস্যা")) to true)
                    }
                }
        }
        viewModelScope.launch {
            realtimeEvents.events
                .filter { it == "activity_logs" }
                .collectLatest {
                    delay(200)
                    runCatching { refreshActivityLogs() }.onFailure { error ->
                        _toastEvent.emit(("Activity log রিফ্রেশ ব্যর্থ: " + (error.message ?: "অজানা সমস্যা")) to true)
                    }
                }
        }
    }

    suspend fun ensureStaffLoaded() {
        if (!staffLoaded) refreshStaff()
    }

    suspend fun refreshStaff() = staffRefreshMutex.withLock {
        _staff.value = repository.fetchStaff()
        staffLoaded = true
    }

    suspend fun ensureActivityLogsLoaded() {
        if (!activityLogsLoaded) refreshActivityLogs()
    }

    suspend fun refreshActivityLogs() = activityRefreshMutex.withLock {
        _activityLogs.value = repository.fetchLogs()
        activityLogsLoaded = true
    }

    fun runStaffTask(successMessage: String, block: suspend () -> Unit) =
        viewModelScope.launch {
            try {
                block()
                refreshStaff()
                _toastEvent.emit(successMessage to false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _toastEvent.emit("ব্যর্থ: ${error.message}" to true)
            }
        }

    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String) =
        repository.saveStaff(id, name, email, pass, role)

    suspend fun toggleBlockStaff(id: String, makeActive: Boolean) =
        repository.toggleBlockStaff(id, makeActive)
}
