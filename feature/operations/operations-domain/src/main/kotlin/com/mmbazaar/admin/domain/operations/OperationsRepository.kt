package com.mmbazaar.admin.domain.operations

import com.mmbazaar.admin.data.model.ActivityLog
import com.mmbazaar.admin.data.model.StaffMember

/** Operations-owned contract for staff administration and activity history. */
interface OperationsRepository {
    suspend fun fetchStaff(): List<StaffMember>
    suspend fun saveStaff(id: String?, name: String, email: String, pass: String, role: String)
    suspend fun toggleBlockStaff(id: String, makeActive: Boolean)
    suspend fun fetchLogs(): List<ActivityLog>
    suspend fun fetchLogsPage(offset: Int, limit: Int): List<ActivityLog>
    suspend fun logActivity(action: String)
}
