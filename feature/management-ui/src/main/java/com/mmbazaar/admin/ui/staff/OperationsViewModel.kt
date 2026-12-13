package com.mmbazaar.admin.ui.staff
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyOperationsRepository
import com.mmbazaar.admin.data.repository.contracts.OperationsRepository

class OperationsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OperationsRepository = LegacyOperationsRepository(AdminRepository(SupabaseClient(app)))
    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String) =
        repository.saveStaff(id, name, email, pass, role)
    suspend fun toggleBlockStaff(id: String, makeActive: Boolean) = repository.toggleBlockStaff(id, makeActive)
}
