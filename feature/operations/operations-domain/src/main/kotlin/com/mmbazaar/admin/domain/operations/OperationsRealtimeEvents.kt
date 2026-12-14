package com.mmbazaar.admin.domain.operations

import kotlinx.coroutines.flow.Flow

/** Stable Operations-facing stream of backend table changes. */
interface OperationsRealtimeEvents {
    val events: Flow<String>
}

/** Application composition boundary for Operations realtime events. */
interface OperationsRealtimeEventsProvider {
    val operationsRealtimeEvents: OperationsRealtimeEvents
}
