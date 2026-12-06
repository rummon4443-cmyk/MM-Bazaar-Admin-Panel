package com.mmbazaar.admin

import android.app.Application
import android.util.Log
import com.google.android.material.color.DynamicColors

class MMBazaarAdminApp : Application() {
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
