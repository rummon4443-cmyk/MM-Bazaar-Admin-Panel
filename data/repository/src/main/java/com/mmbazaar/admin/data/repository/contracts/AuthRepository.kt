package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface AuthRepository {
    suspend fun verifySessionOrLogin(email: String?, pass: String?): Result<Pair<String, AdminRole>>
}
