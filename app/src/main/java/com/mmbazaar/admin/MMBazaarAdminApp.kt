package com.mmbazaar.admin

import android.app.Application
import android.util.Log
import com.google.android.material.color.DynamicColors
import com.mmbazaar.admin.data.remote.SupabaseClient
import com.mmbazaar.admin.data.repository.AdminRepository
import com.mmbazaar.admin.data.repository.LegacyCustomerRepository
import com.mmbazaar.admin.data.repository.LegacyFinanceRepository
import com.mmbazaar.admin.ui.FeatureRepositoryOwner
import com.mmbazaar.admin.domain.customer.CustomerRepository
import com.mmbazaar.admin.domain.finance.FinanceRepository

class MMBazaarAdminApp : Application(), FeatureRepositoryOwner {
    override val financeRepository: FinanceRepository by lazy {
        LegacyFinanceRepository(AdminRepository(SupabaseClient(this)))
    }

    override val customerRepository: CustomerRepository by lazy {
        LegacyCustomerRepository(AdminRepository(SupabaseClient(this)))
    }

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)

        // Preserve the previous process crash so the next launch can expose its stack trace.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val report = buildString {
                    append("Thread: ").append(thread.name).append('\n')
                    append(Log.getStackTraceString(error))
                }
                getSharedPreferences("startup_diagnostics", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash_report", report)
                    .commit()
            }
            previousHandler?.uncaughtException(thread, error)
        }
    }
}
