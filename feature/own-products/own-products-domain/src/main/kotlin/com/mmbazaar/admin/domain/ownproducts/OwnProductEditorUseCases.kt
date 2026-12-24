package com.mmbazaar.admin.domain.ownproducts

import com.mmbazaar.admin.core.contracts.CategoryDirectory
import com.mmbazaar.admin.core.model.Category

class GetOwnProductCategoriesUseCase(private val directory: CategoryDirectory) {
    suspend operator fun invoke(): List<Category> = directory.fetchCategories()
}

class UploadOwnProductImageUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(imageJpeg: ByteArray): String {
        require(imageJpeg.isNotEmpty()) { "ছবির ডেটা খালি" }
        return repository.uploadImage(imageJpeg)
    }
}
