package com.mmbazaar.admin.domain.dashboard

import kotlinx.coroutines.flow.Flow

/** Stable feature-facing stream of backend table changes used to refresh Dashboard projections. */
interface DashboardRealtimeEvents {
    val events: Flow<String>
}

/** Application composition boundary for Dashboard realtime events. */
interface DashboardRealtimeEventsProvider {
    val dashboardRealtimeEvents: DashboardRealtimeEvents
}
