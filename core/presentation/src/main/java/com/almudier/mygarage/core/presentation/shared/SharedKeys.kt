package com.almudier.mygarage.core.presentation.shared

import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.presentation.motion.GarageSharedKey

/** Parts of a record that travel between its list row and its detail screen. The container takes its content along. */
enum class RecordPart { Container }

/** The Add button of the tabs and the form it opens. */
val AddRecordKey = GarageSharedKey("add-record", "")

/** Give the same key to both ends: `Modifier.garageSharedRow(sharedKey(record.id, RecordPart.Container), …)`. */
fun sharedKey(recordId: String, part: RecordPart) = GarageSharedKey("record-${part.name}", recordId)

/** What decides where a record stands in a list: the `place` of its row and its card. */
val MaintenanceRecord.placeInList: Any get() = date to type

/** The photo of a car, which travels between the garage list, the car's header and its profile. */
fun carPhotoKey(vehicleId: String) = GarageSharedKey("car-photo", vehicleId)
