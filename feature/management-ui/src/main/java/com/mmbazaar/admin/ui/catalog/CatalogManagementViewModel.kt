package com.mmbazaar.admin.ui.catalog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.domain.catalog.CatalogRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

/** Compatibility commands for category dialogs, backed by the Catalog feature repository. */
class CatalogManagementViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: CatalogRepository =
        (app as? FeatureRepositoryOwner)?.catalogRepository
            ?: error("Application must provide CatalogRepository")

    suspend fun saveCategory(id: String?, name: String, order: Int, active: Boolean) =
        repository.saveCategory(id, name, order, active)

    suspend fun deleteCategory(id: String) = repository.deleteCategory(id)
}
