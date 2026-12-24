package com.almudier.mygarage.core.presentation.shared

import androidx.annotation.StringRes
import com.almudier.mygarage.core.domain.vehicle.RecordType

/** Picks the string variant matching this record type. */
@StringRes
fun RecordType.pick(@StringRes maintenance: Int, @StringRes upgrade: Int, @StringRes detailing: Int): Int = when (this) {
    RecordType.MAINTENANCE -> maintenance
    RecordType.UPGRADE -> upgrade
    RecordType.DETAILING -> detailing
}
