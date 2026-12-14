package com.mmbazaar.admin.domain.dashboard

/** Application composition boundary for the Dashboard feature. */
interface DashboardRepositoryProvider {
    val dashboardRepository: DashboardRepository
}
