package com.almudier.mygarage.widget

import android.content.Context
import com.almudier.mygarage.core.domain.maintenance.DEFAULT_SERVICE_INTERVALS
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.MonthSpend
import com.almudier.mygarage.core.domain.maintenance.ReminderState
import com.almudier.mygarage.core.domain.maintenance.ReminderStatus
import com.almudier.mygarage.core.domain.maintenance.monthlySpend
import com.almudier.mygarage.core.domain.maintenance.reminderStatuses
import com.almudier.mygarage.core.domain.maintenance.totalsByType
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.shared.displayName
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import java.time.LocalDate

private const val LOAD_TIMEOUT_MS = 20_000L
private const val WIDGET_MONTHS = 4

/** What the home-screen widget shows. */
sealed interface GarageWidgetState {
    /** No car is picked, or the picked one no longer exists. */
    data object NoCar : GarageWidgetState

    /** A car is picked, but it or its records can't be read. */
    data object LoadFailed : GarageWidgetState

    data class Ready(
        val carName: String,
        val currency: String,
        val byType: Map<RecordType, Double>,
        /** The last four months, oldest first; the last one is this month. */
        val months: List<MonthSpend>,
        /** Most urgent first; services never logged come last. */
        val reminders: List<ReminderStatus>,
    ) : GarageWidgetState {
        val total: Double get() = byType.values.sum()
        val thisMonth: Double get() = months.last().total
        val isNothingLogged: Boolean get() = reminders.all { it.state == ReminderState.NO_RECORD }

        /** The first service that is overdue or due soon. */
        val urgent: ReminderStatus?
            get() = reminders.firstOrNull { it.state == ReminderState.OVERDUE || it.state == ReminderState.DUE_SOON }
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface GarageWidgetEntryPoint {
    fun vehicleRepository(): VehicleRepository
    fun maintenanceRepository(): MaintenanceRepository
    fun appSettingsRepository(): AppSettingsRepository
}

/** Loads the picked car's spend and services once, for a widget update. */
suspend fun loadGarageWidgetState(context: Context): GarageWidgetState {
    val entryPoint = EntryPointAccessors.fromApplication(context.applicationContext, GarageWidgetEntryPoint::class.java)
    return loadGarageWidgetState(
        vehicles = entryPoint.vehicleRepository(),
        maintenance = entryPoint.maintenanceRepository(),
        settings = entryPoint.appSettingsRepository(),
        today = LocalDate.now(),
    )
}

internal suspend fun loadGarageWidgetState(
    vehicles: VehicleRepository,
    maintenance: MaintenanceRepository,
    settings: AppSettingsRepository,
    today: LocalDate,
): GarageWidgetState = try {
    withTimeout(LOAD_TIMEOUT_MS) {
        val vehicleId = settings.selectedVehicleId.first() ?: return@withTimeout GarageWidgetState.NoCar
        val vehicle = vehicles.observeVehicle(vehicleId).first() ?: return@withTimeout GarageWidgetState.NoCar
        val records = maintenance.observeRecords(vehicleId).first()
        val intervals = settings.serviceIntervals.first().ifEmpty { DEFAULT_SERVICE_INTERVALS }
        GarageWidgetState.Ready(
            carName = vehicle.displayName,
            currency = settings.currency.first(),
            byType = totalsByType(records),
            months = monthlySpend(records, WIDGET_MONTHS, today),
            reminders = reminderStatuses(intervals, records, today),
        )
    }
} catch (_: TimeoutCancellationException) {
    GarageWidgetState.LoadFailed
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    GarageWidgetState.LoadFailed
}
