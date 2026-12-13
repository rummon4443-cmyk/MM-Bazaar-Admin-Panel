package com.mmbazaar.admin.data.repository.contracts

import android.graphics.Bitmap
import com.mmbazaar.admin.data.model.*
import kotlinx.serialization.json.JsonObject

interface OperationsRepository {
    suspend fun fetchStaff(): List<StaffMember>
    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String)
    suspend fun toggleBlockStaff(id: String, makeActive: Boolean)
    suspend fun fetchLogs(): List<ActivityLog>
    suspend fun logActivity(action: String)
}
