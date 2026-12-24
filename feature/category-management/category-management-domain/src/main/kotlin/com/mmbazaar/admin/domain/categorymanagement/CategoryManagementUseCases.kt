package com.mmbazaar.admin.domain.categorymanagement

import com.mmbazaar.admin.core.model.Category

class GetCategoriesUseCase(private val repository: CategoryManagementRepository) {
    suspend operator fun invoke(): List<Category> = repository.fetchCategories()
}

class SaveCategoryUseCase(private val repository: CategoryManagementRepository) {
    suspend operator fun invoke(id: String?, name: String, sortOrder: Int, active: Boolean) {
        require(name.isNotBlank()) { "ক্যাটাগরির নাম আবশ্যক" }
        require(sortOrder >= 0) { "সাজানোর ক্রম শূন্য বা তার বেশি হতে হবে" }
        repository.saveCategory(id, name.trim(), sortOrder, active)
    }
}

class DeleteCategoryUseCase(private val repository: CategoryManagementRepository) {
    suspend operator fun invoke(id: String) {
        require(id.isNotBlank()) { "ক্যাটাগরির পরিচয় পাওয়া যায়নি" }
        repository.deleteCategory(id)
    }
}
