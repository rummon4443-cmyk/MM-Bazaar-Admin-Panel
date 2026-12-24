package com.mmbazaar.admin.domain.ownproducts

class UploadOwnProductImageUseCase(private val repository: OwnProductRepository) {
    suspend operator fun invoke(imageJpeg: ByteArray): String {
        require(imageJpeg.isNotEmpty()) { "ছবির ডেটা খালি" }
        return repository.uploadImage(imageJpeg)
    }
}
