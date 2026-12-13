package com.mmbazaar.admin.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.domain.auth.AuthRepository
import com.mmbazaar.admin.domain.auth.AuthRepositoryProvider

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: AuthRepository =
        (app as? AuthRepositoryProvider)?.authRepository
            ?: error("Application must provide AuthRepository")

    val currentUserId: String?
        get() = repository.currentUserId

    suspend fun verifySessionOrLogin(
        email: String?,
        pass: String?
    ): Result<Pair<String, AdminRole>> = repository.verifySessionOrLogin(email, pass)

    suspend fun signOut() = repository.signOut()
}
