package com.almudier.mygarage.core.presentation.shared

import androidx.compose.material3.Icon
import com.almudier.mygarage.core.presentation.motion.GarageSharedKey

/** Parts of a record that travel between its list row and its detail screen. */
enum class RecordPart { Container, Icon, Title, Amount }

/** The Add button of the tabs and the form it opens. */
val AddRecordKey = GarageSharedKey("add-record", "")

/** Parts of a car that travel between the garage list, the car's header and its profile. */
enum class CarPart { Container, Photo, Name }

/** Give the same key to both ends: `Modifier.garageSharedElement(sharedKey(record.id, RecordPart.Icon))`. */
fun sharedKey(recordId: String, part: RecordPart) = GarageSharedKey("record-${part.name}", recordId)

/** The car version of the record key. */
fun sharedKey(vehicleId: String, part: CarPart) = GarageSharedKey("car-${part.name}", vehicleId)
