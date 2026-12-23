package com.almudier.mygarage.core.domain.maintenance

import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import java.time.LocalDate

/** What a service cost the last time, and where it was done ([place] is empty when that wasn't logged). */
data class LastLogged(val cost: Double, val place: String)

/** The newest detailing record in [records] with an item named [service], or null. On equal dates the first in the list wins. */
fun lastDetailing(records: List<MaintenanceRecord>, service: String): LastLogged? =
    records
        .filter { it.type == RecordType.Detailing }
        .mapNotNull { record -> record.items.firstOrNull { it.isNamed(service) }?.let { record to it } }
        .maxByOrNull { (record, _) -> runCatching { LocalDate.parse(record.date) }.getOrDefault(LocalDate.MIN) }
        ?.let { (record, item) -> LastLogged(item.costWithLabor, record.workshop.trim()) }

private fun MaintenanceItem.isNamed(name: String) = service.trim().equals(name.trim(), ignoreCase = true)

/** Older detailing items can have labor. Added as decimals, because 0.1 + 0.2 as doubles is 0.30000000000000004. */
private val MaintenanceItem.costWithLabor: Double
    get() = (cost.toBigDecimal() + laborCost.toBigDecimal()).toDouble()
