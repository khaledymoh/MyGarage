package com.almudier.mygarage.core.data.maintenance

import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord

/** The records of user [uid] as last seen, by car, kept in memory for `MaintenanceRepository.knownRecord`. */
internal data class KnownRecords(val uid: String? = null, private val byCar: Map<String, Map<String, MaintenanceRecord>> = emptyMap()) {
    fun of(uid: String): KnownRecords = if (uid == this.uid) this else KnownRecords(uid)

    fun get(vehicleId: String, recordId: String): MaintenanceRecord? = byCar[vehicleId]?.get(recordId)

    fun withAll(vehicleId: String, records: List<MaintenanceRecord>): KnownRecords =
        copy(byCar = byCar + (vehicleId to records.associateBy { it.id }))

    /** [record] is null when it was deleted. */
    fun with(vehicleId: String, recordId: String, record: MaintenanceRecord?): KnownRecords {
        val others = byCar[vehicleId].orEmpty() - recordId
        return copy(byCar = byCar + (vehicleId to if (record == null) others else others + (recordId to record)))
    }
}
