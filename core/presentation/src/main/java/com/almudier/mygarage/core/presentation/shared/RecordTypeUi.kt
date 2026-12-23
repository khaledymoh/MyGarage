package com.almudier.mygarage.core.presentation.shared

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.R
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.theme.GarageAccent
import com.almudier.mygarage.core.presentation.theme.GarageColors
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme

val RecordType.accent: GarageAccent
    @Composable
    get() = GarageDesignTheme.colors.accentOf(this)

/** The only place a record type maps to its colour. In a composition use [accent]. */
fun GarageColors.accentOf(type: RecordType): GarageAccent = when (type) {
    RecordType.Maintenance -> accent1
    RecordType.Upgrade -> accent2
    RecordType.Detailing -> accent3
}

val RecordType.icon: ImageVector
    get() = when (this) {
        RecordType.Maintenance -> GarageIcons.Maintenance
        RecordType.Upgrade -> GarageIcons.Upgrade
        RecordType.Detailing -> GarageIcons.Detailing
    }

/** Singular label: "Maintenance", "Upgrade", "Detailing". */
@get:StringRes
val RecordType.label: Int
    get() = when (this) {
        RecordType.Maintenance -> R.string.common_maintenance
        RecordType.Upgrade -> R.string.common_upgrade
        RecordType.Detailing -> R.string.common_detailing
    }

/** Plural label for filters and totals: "Maintenance", "Upgrades", "Detailing". */
@get:StringRes
val RecordType.pluralLabel: Int
    get() = when (this) {
        RecordType.Maintenance -> R.string.type_plural_maintenance
        RecordType.Upgrade -> R.string.type_plural_upgrade
        RecordType.Detailing -> R.string.type_plural_detailing
    }
