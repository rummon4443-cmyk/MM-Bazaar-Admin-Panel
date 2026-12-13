package com.mmbazaar.admin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.data.remote.SupabaseClient
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Application shell state only: authenticated admin identity, authorization,
 * feedback events and the shared realtime transport lifecycle.
 * Feature data and commands live in their owning feature ViewModels/repositories.
 */
class AdminViewModel(app: Application) : AndroidViewModel(app) {
    val client = SupabaseClient(app)
    val adminName = MutableStateFlow("Admin")
    val adminRole = MutableStateFlow(AdminRole.ADMIN)
    val toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 8)

    private var realtimeStarted = false

    fun startRealtime() {
        if (realtimeStarted) return
        realtimeStarted = true
        client.connectRealtime(viewModelScope) { }
    }

    fun stopRealtime() { client.disconnectRealtime() }

    fun isSectionAllowed(key: String) = AdminAccessPolicy.isAllowed(adminRole.value, key)

    fun showMsg(msg: String, isError: Boolean = false) {
        viewModelScope.launch { toastEvent.emit(msg to isError) }
    }

    override fun onCleared() {
        client.disconnectRealtime()
        super.onCleared()
    }
}
