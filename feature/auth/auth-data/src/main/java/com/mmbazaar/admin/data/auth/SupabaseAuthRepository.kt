package com.mmbazaar.admin.data.auth

import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.data.model.AppUser
import com.mmbazaar.admin.data.model.StaffMember
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.domain.auth.AuthRepository
import kotlinx.serialization.decodeFromString

/** Direct Supabase authentication and admin/staff authorization. */
class SupabaseAuthRepository(
    private val client: SupabaseClient
) : AuthRepository {
    private val json = client.json

    override val currentUserId: String?
        get() = client.currentUserId

    override suspend fun verifySessionOrLogin(
        email: String?,
        pass: String?
    ): Result<Pair<String, AdminRole>> = runCatching {
        if (!email.isNullOrBlank() && !pass.isNullOrBlank()) client.signIn(email, pass)
        val uid = client.currentUserId ?: throw Exception("সেশন নেই")
        val users = json.decodeFromString<List<AppUser>>(
            client.get("users?select=*&id=eq.$uid")
        )
        val user = users.firstOrNull()
        if (user != null && user.role == "admin") {
            return@runCatching user.name.ifBlank { "Super Admin" } to AdminRole.ADMIN
        }

        val staffRows = json.decodeFromString<List<StaffMember>>(
            client.get("staff?select=*&id=eq.$uid")
        )
        val staff = staffRows.firstOrNull()
        if (staff != null) {
            if (!staff.is_active) {
                client.signOut()
                throw Exception("আপনার স্টাফ অ্যাকাউন্ট ব্লক করা হয়েছে")
            }
            return@runCatching staff.name.ifBlank { "Staff" } to AdminRole.from(staff.role)
        }

        client.signOut()
        throw Exception("অননুমোদিত অ্যাকাউন্ট!")
    }

    override suspend fun signOut() {
        client.signOut()
    }
}
