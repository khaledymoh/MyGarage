package com.almudier.mygarage.vehicle.presentation.common

import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand
import com.almudier.mygarage.core.presentation.navigation.Navigator
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow

/** Holds one [car]. Saves and deletions are only noted, and answer with [saveResult] and [deleteResult]. */
class FakeVehicleRepository(car: Vehicle? = null) : VehicleRepository {
    val car = MutableStateFlow(car)
    /** What reading the car answers, when it should be something else than [car]. */
    var source: Flow<Vehicle?>? = null
    var saveResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)
    /** Lets a test look at the time between the start and the end of a save. */
    var beforeSaveEnds: suspend () -> Unit = {}
    val saved = mutableListOf<Vehicle>()
    val deleted = mutableListOf<String>()

    override fun knownVehicles(): List<Vehicle>? = null
    override fun knownVehicle(id: String): Vehicle? = car.value
    override fun observeVehicles(): Flow<List<Vehicle>> = emptyFlow()
    override fun observeVehicle(id: String): Flow<Vehicle?> = source ?: car

    override suspend fun deleteVehicle(id: String): Result<Unit> {
        deleted += id
        return deleteResult
    }

    override suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle> {
        saved += vehicle
        beforeSaveEnds()
        return saveResult.map { vehicle }
    }
}

/**
 * Records that can fail. Each collection answers with [answer] as it is at that moment, then waits; [fail] ends it with an error.
 */
class FailingRecords(var answer: Result<List<MaintenanceRecord>>) {
    private val failures = MutableSharedFlow<Throwable>()

    val flow: Flow<List<MaintenanceRecord>> = flow {
        emit(answer.getOrThrow())
        failures.collect { throw it }
    }

    suspend fun fail(error: Throwable) = failures.emit(error)
}

class FakeMaintenanceRepository(var records: Flow<List<MaintenanceRecord>>) : MaintenanceRepository {
    override fun knownRecord(vehicleId: String, recordId: String): MaintenanceRecord? = null
    override fun observeRecords(vehicleId: String): Flow<List<MaintenanceRecord>> = records
    override fun observeRecord(vehicleId: String, recordId: String): Flow<MaintenanceRecord?> = emptyFlow()
    override suspend fun loadReceipt(vehicleId: String, recordId: String): Result<String?> = Result.success(null)
    override suspend fun saveRecord(record: MaintenanceRecord): Result<MaintenanceRecord> = Result.success(record)
    override suspend fun deleteRecord(vehicleId: String, recordId: String): Result<Unit> = Result.success(Unit)
}

class FakeAppSettings : AppSettingsRepository {
    override val selectedVehicleId = MutableStateFlow<String?>("car")
    override val currency = MutableStateFlow("JOD")
    override val appearance = MutableStateFlow(AppearanceMode.System)
    override val serviceIntervals = MutableStateFlow(emptyList<ServiceInterval>())

    override suspend fun selectVehicle(id: String?) {
        selectedVehicleId.value = id
    }

    override suspend fun setCurrency(code: String) = Unit
    override suspend fun setAppearance(mode: AppearanceMode) = Unit
    override suspend fun setIntervalMonths(id: String, months: Int) = Unit
}

class FakeNavigator : Navigator {
    override val commands: Flow<NavigationCommand> = emptyFlow()
    val replacedWith = mutableListOf<NavKey>()
    var backCount = 0

    override fun navigate(key: NavKey, popUpToInclusive: NavKey?) = Unit

    override fun back(from: KClass<out NavKey>) {
        backCount++
    }

    override fun replaceAll(key: NavKey) {
        replacedWith += key
    }
}
