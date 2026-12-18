package com.mmbazaar.admin.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.domain.auth.AuthRepository
import com.mmbazaar.admin.domain.auth.AuthRepositoryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: AuthRepository =
        (app as? AuthRepositoryProvider)?.authRepository
            ?: error("Application must provide AuthRepository")

    val currentUserId: String?
        get() = repository.currentUserId

    // Android Keystore and SharedPreferences access must not run on the UI thread.
    suspend fun hasExistingSession(): Boolean = withContext(Dispatchers.IO) {
        !repository.currentUserId.isNullOrBlank()
    }

    suspend fun verifySessionOrLogin(
        email: String?,
        pass: String?
    ): Result<Pair<String, AdminRole>> = repository.verifySessionOrLogin(email, pass)

    suspend fun signOut() = repository.signOut()
}
