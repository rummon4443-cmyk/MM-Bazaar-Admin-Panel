package com.mmbazaar.admin.domain.auth

import com.mmbazaar.admin.core.model.AdminRole

/** Domain contract for administrator authentication and session lifecycle. */
interface AuthRepository {
    val currentUserId: String?
    suspend fun verifySessionOrLogin(email: String?, pass: String?): Result<Pair<String, AdminRole>>
    suspend fun signOut()
}
