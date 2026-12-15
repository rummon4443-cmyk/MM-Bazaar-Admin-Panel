package com.mmbazaar.admin.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.data.model.AdminAccessPolicy
import com.mmbazaar.admin.data.model.AdminRole
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Shell-only admin identity, role authorization and user feedback state. */
class AdminSessionViewModel : ViewModel() {
    val adminName = MutableStateFlow("Admin")
    val adminRole = MutableStateFlow(AdminRole.MANAGER)
    val toastEvent = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 8)

    fun isSectionAllowed(key: String) = AdminAccessPolicy.isAllowed(adminRole.value, key)

    fun showMsg(message: String, isError: Boolean = false) {
        viewModelScope.launch { toastEvent.emit(message to isError) }
    }
}
