package com.mmbazaar.admin.ui.products

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mmbazaar.admin.core.model.Category
import com.mmbazaar.admin.domain.categorymanagement.CategoryManagementRepositoryProvider
import com.mmbazaar.admin.domain.categorymanagement.GetCategoriesUseCase
import com.mmbazaar.admin.domain.categorymanagement.SaveCategoryUseCase
import com.mmbazaar.admin.domain.categorymanagement.DeleteCategoryUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Category-management state is owned by this feature, not the broad catalog ViewModel. */
class CategoryManagementViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as? CategoryManagementRepositoryProvider)?.categoryManagementRepository
        ?: error("Application must provide CategoryManagementRepository")
    private val getCategories = GetCategoriesUseCase(repository)
    private val saveCategory = SaveCategoryUseCase(repository)
    private val deleteCategory = DeleteCategoryUseCase(repository)
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _events = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    fun refresh() = viewModelScope.launch {
        try {
            _categories.value = withContext(Dispatchers.IO) { getCategories() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _events.emit("ক্যাটাগরি লোড হয়নি: ${error.message}" to true)
        }
    }

    fun save(id: String?, name: String, order: Int, active: Boolean) = viewModelScope.launch {
        try {
            val categories = withContext(Dispatchers.IO) {
                saveCategory(id, name, order, active)
                getCategories()
            }
            _categories.value = categories
            _events.emit((if (id == null) "ক্যাটাগরি তৈরি হয়েছে" else "ক্যাটাগরি আপডেট হয়েছে") to false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _events.emit("ক্যাটাগরি সেভ হয়নি: ${error.message}" to true)
        }
    }

    fun delete(id: String) = viewModelScope.launch {
        try {
            val categories = withContext(Dispatchers.IO) {
                deleteCategory(id)
                getCategories()
            }
            _categories.value = categories
            _events.emit("ক্যাটাগরি ডিলিট হয়েছে" to false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _events.emit("ক্যাটাগরি ডিলিট হয়নি: ${error.message}" to true)
        }
    }
}
