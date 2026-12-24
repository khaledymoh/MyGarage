package com.almudier.mygarage.core.domain.maintenance

import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

interface MaintenanceRepository {
    /**
     * A record as last seen by this run of the app, without waiting; null when it wasn't seen yet. For the
     * first frame of its page, so its row can grow into it. Observe the record for what is true now.
     */
    fun knownRecord(vehicleId: String, recordId: String): MaintenanceRecord?

    fun observeRecords(vehicleId: String): Flow<List<MaintenanceRecord>>
    fun observeRecord(vehicleId: String, recordId: String): Flow<MaintenanceRecord?>
    suspend fun saveRecord(record: MaintenanceRecord): Result<MaintenanceRecord>
    suspend fun deleteRecord(vehicleId: String, recordId: String): Result<Unit>

    /** The record's receipt as a `data:` URI, or null when it has none. */
    suspend fun loadReceipt(vehicleId: String, recordId: String): Result<String?>
}
