package com.mmbazaar.admin.domain.categorymanagement

import com.mmbazaar.admin.core.model.Category

/** Category-management contract, isolated from product-catalog internals. */
interface CategoryManagementRepository {
    suspend fun fetchCategories(): List<Category>
    suspend fun saveCategory(id: String?, name: String, sortOrder: Int, active: Boolean)
    suspend fun deleteCategory(id: String)
}

interface CategoryManagementRepositoryProvider {
    val categoryManagementRepository: CategoryManagementRepository
}
