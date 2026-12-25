package com.almudier.mygarage.vehicle.presentation.common

import com.almudier.mygarage.core.domain.vehicle.RecordType
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * What another tab wants the Log to show. A request waits here until the Log of its car takes it, because the Log may not
 * exist yet. Only the last one counts.
 */
@ActivityRetainedScoped
class LogRequests @Inject constructor() {
    private val pending = MutableStateFlow<LogRequest?>(null)

    /** Asks the Log of [vehicleId] to show only records of [type]. */
    fun show(vehicleId: String, type: RecordType) {
        pending.value = LogRequest(vehicleId, type)
    }

    /** The types asked for in the Log of [vehicleId]. Each request is handed out once. */
    fun take(vehicleId: String): Flow<RecordType> = pending
        .filterNotNull()
        .filter { it.vehicleId == vehicleId }
        .onEach { pending.compareAndSet(it, null) }
        .map { it.type }
}

/** Not a data class: asking for the same type again is a new request. */
private class LogRequest(val vehicleId: String, val type: RecordType)
