package com.mmbazaar.admin.domain.auth

/** Application composition boundary for the Authentication feature. */
interface AuthRepositoryProvider {
    val authRepository: AuthRepository
}
