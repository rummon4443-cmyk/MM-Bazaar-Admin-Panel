package com.mmbazaar.admin.catalogstudio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.catalogstudio.domain.CatalogStudioRepository
import com.mmbazaar.admin.catalogstudio.domain.CatalogStudioRepositoryProvider
import com.mmbazaar.admin.catalogstudio.domain.StudioCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogStudioUiState(
    val catalogs: List<StudioCatalog> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/** Owns Catalog Studio presentation state and delegates feature operations to its domain contract. */
class CatalogStudioViewModel(application: Application) : AndroidViewModel(application),
    CatalogStudioRepository by (application as CatalogStudioRepositoryProvider).catalogStudioRepository {

    private val _uiState = MutableStateFlow(CatalogStudioUiState())
    val uiState: StateFlow<CatalogStudioUiState> = _uiState.asStateFlow()

    suspend fun refreshCatalogs(): List<StudioCatalog> {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        return try {
            catalogs().also { rows ->
                _uiState.value = CatalogStudioUiState(catalogs = rows)
            }
        } catch (error: Exception) {
            _uiState.value = _uiState.value.copy(isLoading = false, error = error.message)
            throw error
        }
    }
}
