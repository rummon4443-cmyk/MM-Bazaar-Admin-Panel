package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.domain.catalog.CatalogRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Category-only state and commands. */
class CategoryManagementViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CatalogRepositoryProvider)?.catalogRepository
        ?: error("Application must provide CatalogRepository")
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _events = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun refresh() = viewModelScope.launch {
        runCatching { withContext(Dispatchers.IO) { repository.fetchCategories() } }
            .onSuccess { _categories.value = it }
            .onFailure { _events.emit("ক্যাটাগরি লোড হয়নি: ${it.message}" to true) }
    }

    fun save(id: String?, name: String, order: Int, active: Boolean) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                repository.saveCategory(id, name, order, active)
                repository.fetchCategories()
            }
        }.onSuccess {
            _categories.value = it
            _events.emit((if (id == null) "ক্যাটাগরি তৈরি হয়েছে" else "ক্যাটাগরি আপডেট হয়েছে") to false)
        }.onFailure { _events.emit("ক্যাটাগরি সেভ হয়নি: ${it.message}" to true) }
    }

    fun delete(id: String) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                repository.deleteCategory(id)
                repository.fetchCategories()
            }
        }.onSuccess {
            _categories.value = it
            _events.emit("ক্যাটাগরি ডিলিট হয়েছে" to false)
        }.onFailure { _events.emit("ক্যাটাগরি ডিলিট হয়নি: ${it.message}" to true) }
    }
}
