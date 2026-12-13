package com.mmbazaar.admin.ui.staff

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.domain.operations.OperationsRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner

class OperationsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: OperationsRepository =
        (app as? FeatureRepositoryOwner)?.operationsRepository
            ?: error("Application must provide OperationsRepository")

    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String) =
        repository.saveStaff(id, name, email, pass, role)

    suspend fun toggleBlockStaff(id: String, makeActive: Boolean) =
        repository.toggleBlockStaff(id, makeActive)
}
