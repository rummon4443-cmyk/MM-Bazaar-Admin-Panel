package com.mmbazaar.admin.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Process-wide table-change stream shared by feature ViewModels.
 * It carries only table identifiers; each feature refreshes through its own repository.
 */
object RealtimeTableEvents {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val events: SharedFlow<String> = _events

    fun publish(table: String) {
        _events.tryEmit(table)
    }
}
