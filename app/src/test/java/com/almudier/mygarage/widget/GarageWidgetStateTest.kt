package com.almudier.mygarage.widget

import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.ReminderState
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class GarageWidgetStateTest {
    private val today = LocalDate.of(2026, 10, 16)
    private val car = Vehicle("car", "BMW", "330e", 2020, "M Sport", 48600, "", color = "Grey")
    private val settings = FakeSettings()

    private suspend fun load(
        vehicle: Flow<Vehicle?> = flowOf(car),
        records: Flow<List<MaintenanceRecord>> = flowOf(emptyList()),
    ) = loadGarageWidgetState(FakeVehicles(vehicle), FakeMaintenance(records), settings, today)

    private suspend fun ready(vararg records: MaintenanceRecord) = load(records = flowOf(records.toList())) as GarageWidgetState.Ready

    @Test
    fun `no picked car`() = runTest {
        settings.selectedVehicleId.value = null
        assertEquals(GarageWidgetState.NoCar, load())
    }

    @Test
    fun `the picked car is gone`() = runTest {
        assertEquals(GarageWidgetState.NoCar, load(vehicle = flowOf(null)))
    }

    @Test
    fun `the car can't be read`() = runTest {
        assertEquals(GarageWidgetState.LoadFailed, load(vehicle = flow { throw IOException() }))
    }

    @Test
    fun `the records can't be read`() = runTest {
        assertEquals(GarageWidgetState.LoadFailed, load(records = flow { throw IOException() }))
    }

    @Test
    fun `an answer that never comes gives up after 20 seconds`() = runTest {
        assertEquals(GarageWidgetState.LoadFailed, load(records = flow { awaitCancellation() }))
        assertEquals(20_000L, currentTime)
    }

    @Test
    fun `cancelling the update is not a failed load`() = runTest {
        val loading = async { load(records = flow { awaitCancellation() }) }
        runCurrent()
        loading.cancelAndJoin()
        assertTrue(runCatching { loading.await() }.exceptionOrNull() is CancellationException)
    }

    @Test
    fun `no records`() = runTest {
        val state = ready()
        assertEquals("330e M Sport", state.carName)
        assertEquals("JOD", state.currency)
        assertEquals(0.0, state.total, 0.0)
        assertTrue(state.isNothingLogged)
        assertNull(state.urgent)
    }

    @Test
    fun `records without any tracked service`() = runTest {
        val state = ready(record("2026-10-01", 500.0, "Exhaust", RecordType.UPGRADE))
        assertEquals(500.0, state.total, 0.0)
        assertTrue(state.isNothingLogged)
    }

    @Test
    fun `nothing is close`() = runTest {
        val state = ready(record("2026-10-01", 50.0, "Engine oil"))
        assertFalse(state.isNothingLogged)
        assertNull(state.urgent)
    }

    @Test
    fun `the overdue service comes first`() = runTest {
        val state = ready(
            record("2026-10-01", 20.0, "Brake fluid"),
            record("2026-04-10", 50.0, "Engine oil"),
        )
        assertEquals("Engine oil", state.urgent?.interval?.name)
        assertEquals(ReminderState.OVERDUE, state.urgent?.state)
        assertEquals(-6L, state.urgent?.daysLeft)
        assertEquals(state.urgent, state.reminders.first())
    }

    @Test
    fun `this month and the four months`() = runTest {
        val state = ready(
            record("2026-06-30", 7.0, "Engine oil"),
            record("2026-09-05", 1165.0, "Exhaust", RecordType.UPGRADE),
            record("2026-10-05", 950.0, "Wheels", RecordType.UPGRADE),
            record("2026-10-06", 10.0, "Wash", RecordType.DETAILING),
        )
        assertEquals((7..10).map { YearMonth.of(2026, it) }, state.months.map { it.month })
        assertEquals(listOf(0.0, 0.0, 1165.0, 960.0), state.months.map { it.total })
        assertEquals(960.0, state.thisMonth, 0.0)
        assertEquals(2132.0, state.total, 0.0)
        assertEquals(2115.0, state.byType.getValue(RecordType.UPGRADE), 0.0)
    }

    private fun record(date: String, cost: Double, service: String, type: RecordType = RecordType.MAINTENANCE) =
        MaintenanceRecord(date + service, "car", date, 0, "", cost, items = listOf(MaintenanceItem(service)), type = type)
}

private class FakeVehicles(private val vehicle: Flow<Vehicle?>) : VehicleRepository {
    override fun knownVehicles(): List<Vehicle>? = null
    override fun knownVehicle(id: String): Vehicle? = null
    override fun observeVehicles(): Flow<List<Vehicle>> = emptyFlow()
    override fun observeVehicle(id: String): Flow<Vehicle?> = vehicle
    override suspend fun deleteVehicle(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle> = Result.success(vehicle)
}

private class FakeMaintenance(private val records: Flow<List<MaintenanceRecord>>) : MaintenanceRepository {
    override fun knownRecord(vehicleId: String, recordId: String): MaintenanceRecord? = null
    override fun observeRecords(vehicleId: String): Flow<List<MaintenanceRecord>> = records
    override fun observeRecord(vehicleId: String, recordId: String): Flow<MaintenanceRecord?> = emptyFlow()
    override suspend fun saveRecord(record: MaintenanceRecord): Result<MaintenanceRecord> = Result.success(record)
    override suspend fun deleteRecord(vehicleId: String, recordId: String): Result<Unit> = Result.success(Unit)
    override suspend fun loadReceipt(vehicleId: String, recordId: String): Result<String?> = Result.success(null)
}

private class FakeSettings : AppSettingsRepository {
    override val selectedVehicleId = MutableStateFlow<String?>("car")
    override val currency = MutableStateFlow("JOD")
    override val appearance = MutableStateFlow(AppearanceMode.SYSTEM)
    override val serviceIntervals = MutableStateFlow(emptyList<ServiceInterval>())
    override suspend fun selectVehicle(id: String?) = Unit
    override suspend fun setCurrency(code: String) = Unit
    override suspend fun setAppearance(mode: AppearanceMode) = Unit
    override suspend fun setIntervalMonths(id: String, months: Int) = Unit
}
