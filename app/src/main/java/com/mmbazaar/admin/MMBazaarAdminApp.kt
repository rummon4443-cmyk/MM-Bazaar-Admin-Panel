package com.mmbazaar.admin

import android.app.Application
import com.google.android.material.color.DynamicColors

class MMBazaarAdminApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
    }
}
