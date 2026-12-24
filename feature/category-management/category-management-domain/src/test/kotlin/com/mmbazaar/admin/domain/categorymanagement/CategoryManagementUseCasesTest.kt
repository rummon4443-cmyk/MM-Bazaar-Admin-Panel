package com.mmbazaar.admin.domain.categorymanagement

import com.mmbazaar.admin.core.model.Category
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryManagementUseCasesTest {
    private class FakeRepository : CategoryManagementRepository {
        var saved: Triple<String?, String, Int>? = null
        override suspend fun fetchCategories() = listOf(Category(id = "c1", name = "Clothing"))
        override suspend fun saveCategory(id: String?, name: String, sortOrder: Int, active: Boolean) {
            saved = Triple(id, name, sortOrder)
        }
        override suspend fun deleteCategory(id: String) = Unit
    }

    @Test fun saveTrimsNameBeforePersistence() = runBlocking {
        val repository = FakeRepository()
        SaveCategoryUseCase(repository)(null, "  Clothing  ", 2, true)
        assertEquals(Triple(null, "Clothing", 2), repository.saved)
    }

    @Test(expected = IllegalArgumentException::class)
    fun saveRejectsBlankName() = runBlocking {
        SaveCategoryUseCase(FakeRepository())(null, "   ", 1, true)
    }

    @Test(expected = IllegalArgumentException::class)
    fun deleteRejectsBlankId() = runBlocking {
        DeleteCategoryUseCase(FakeRepository())(" ")
    }
}
