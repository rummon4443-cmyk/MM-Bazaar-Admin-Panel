package com.mmbazaar.admin.ui.catalog
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyCatalogRepository
import com.mmbazaar.admin.data.repository.contracts.CatalogRepository
import kotlinx.serialization.json.JsonObject

class CatalogManagementViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository = LegacyCatalogRepository(AdminRepository(SupabaseClient(app)))
    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) = repository.saveCategory(id, name, order, active)
    suspend fun deleteCategory(id: String) = repository.deleteCategory(id)
}
