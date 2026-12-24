package com.almudier.mygarage.core.domain.vehicle

data class Vehicle(
    val id: String,
    val manufacturer: String,
    val model: String,
    val year: Int,
    val trim: String,
    val mileage: Int,
    val plate: String,
    val vin: String = "",
    val color: String,
    val photoUri: String? = null,
)

val EMPTY_VEHICLE = Vehicle(
    id = "",
    manufacturer = "",
    model = "",
    year = 0,
    trim = "",
    mileage = 0,
    plate = "",
    color = "",
    photoUri = null,
)

data class MaintenanceItem(
    val service: String,
    val cost: Double = 0.0,
    val laborCost: Double = 0.0,
    val notes: String = "",
)

data class MaintenanceRecord(
    val id: String,
    val vehicleId: String,
    val date: String,
    val mileage: Int,
    val workshop: String,
    val totalCost: Double? = null,
    val notes: String = "",
    val items: List<MaintenanceItem>,
    val type: RecordType = RecordType.MAINTENANCE,
    /** A receipt photo exists; load it with MaintenanceRepository.loadReceipt. */
    val hasReceipt: Boolean = false,
    /**
     * Receipt image when loaded or being edited: a `data:` URI (stored) or a content/file URI
     * (picked, not saved yet). Null in lists; set to null with [hasReceipt] false to remove it.
     */
    val receipt: String? = null,
)

/** Only maintenance visits track mileage, and only detailing has no separate labor cost. */
enum class RecordType(
    /** What is written to storage. Never change it: older versions and saved records use the same text. */
    val storedValue: String,
) {
    MAINTENANCE("Maintenance"),
    UPGRADE("Upgrade"),
    DETAILING("Detailing");

    val tracksMileage: Boolean get() = this == MAINTENANCE
    val tracksLabor: Boolean get() = this != DETAILING

    companion object {
        /** Null when [value] is missing or unknown. Upper and lower case don't matter. */
        fun fromStored(value: String?): RecordType? = entries.firstOrNull { it.storedValue.equals(value, ignoreCase = true) }
    }
}

val EMPTY_MAINTENANCE_RECORD = MaintenanceRecord(
    id = "",
    vehicleId = "",
    date = "",
    mileage = 0,
    workshop = "",
    items = emptyList(),
)

/** The odometer can't read lower than the mileage logged at the latest service. */
fun Vehicle.withServiceMileage(records: List<MaintenanceRecord>): Vehicle {
    val latestService = records.maxOfOrNull { it.mileage } ?: return this
    return if (latestService > mileage) copy(mileage = latestService) else this
}
