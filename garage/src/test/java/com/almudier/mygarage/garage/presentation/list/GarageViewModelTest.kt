package com.almudier.mygarage.garage.presentation.list

import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.garage.presentation.list.GarageContract.Intent
import kotlin.reflect.KClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GarageViewModelTest {
    private val noConnection = NetworkException(NetworkError.NoConnection)
    private val bmw = Vehicle("bmw", "BMW", "330e", 2020, "M Sport", 48600, "21-88330", color = "White")
    private val ford = Vehicle("ford", "Ford", "Fusion", 2017, "Titanium", 142350, "", color = "Blue")
    private val vehicles = FakeVehicles()
    private val records = FakeRecords()
    private val snackbar = SnackbarManager()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun garage() = GarageViewModel(NoNavigator, snackbar, NoSettings, vehicles, records)

    private fun recordOf(car: Vehicle) = listOf(MaintenanceRecord("r-${car.id}", car.id, "2026-10-12", 48600, "", 50.0, items = emptyList()))

    private fun TestScope.errors(): List<SnackbarEvent> = mutableListOf<SnackbarEvent>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { seen += it } }
    }

    @Test
    fun `a failure with no known cars is not an empty garage`() = runTest {
        val errors = errors()
        vehicles.cars = flow { throw noConnection }
        val state = garage().uiState.value
        assertTrue(state.loadFailed)
        assertFalse(state.isLoading)
        assertEquals(1, errors.size)
    }

    @Test
    fun `trying again shows the cars and their records`() = runTest {
        vehicles.cars = flow { throw noConnection }
        val garage = garage()
        garage.onEvent(Intent.Retry)
        assertTrue(garage.uiState.value.loadFailed)

        vehicles.cars = flowOf(listOf(bmw))
        records.byCar["bmw"] = flowOf(recordOf(bmw))
        garage.onEvent(Intent.Retry)

        val state = garage.uiState.value
        assertFalse(state.loadFailed)
        assertFalse(state.isLoading)
        assertEquals(listOf(bmw), state.vehicles)
        assertEquals(mapOf("bmw" to recordOf(bmw)), state.records)
    }

    @Test
    fun `cars known from before stay when loading fails`() = runTest {
        val errors = errors()
        vehicles.known = listOf(bmw, ford)
        vehicles.cars = flow { throw noConnection }
        val state = garage().uiState.value
        assertEquals(listOf(bmw, ford), state.vehicles)
        assertFalse(state.loadFailed)
        assertFalse(state.isLoading)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a failure after the cars were shown keeps them and their totals`() = runTest {
        val errors = errors()
        val end = MutableStateFlow(false)
        records.byCar["bmw"] = flow { emit(recordOf(bmw)); awaitCancellation() }
        vehicles.cars = flow {
            emit(listOf(bmw))
            end.collect { if (it) throw noConnection }
        }
        val garage = garage()

        end.value = true

        val state = garage.uiState.value
        assertEquals(listOf(bmw), state.vehicles)
        assertEquals(mapOf("bmw" to recordOf(bmw)), state.records)
        assertFalse(state.loadFailed)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a garage that is really empty offers the first car`() = runTest {
        val errors = errors()
        vehicles.cars = flowOf(emptyList())
        val state = garage().uiState.value
        assertTrue(state.vehicles.isEmpty())
        assertFalse(state.isLoading)
        assertFalse(state.loadFailed)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `one car's records failing leaves the others`() = runTest {
        val errors = errors()
        vehicles.cars = flowOf(listOf(bmw, ford))
        records.byCar["bmw"] = flow { throw noConnection }
        records.byCar["ford"] = flowOf(recordOf(ford))
        val state = garage().uiState.value
        assertEquals(mapOf("ford" to recordOf(ford)), state.records)
        assertEquals(listOf(bmw, ford), state.vehicles)
        assertFalse(state.loadFailed)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a car whose records are slow doesn't hold back the others`() = runTest {
        vehicles.cars = flowOf(listOf(bmw, ford))
        records.byCar["bmw"] = flow { awaitCancellation() }
        records.byCar["ford"] = flowOf(recordOf(ford))
        assertEquals(setOf("ford"), garage().uiState.value.records.keys)
    }

    @Test
    fun `when every car's records fail there is one message`() = runTest {
        val errors = errors()
        vehicles.cars = flowOf(listOf(bmw, ford))
        records.byCar["bmw"] = flow { throw noConnection }
        records.byCar["ford"] = flow { throw noConnection }
        assertTrue(garage().uiState.value.records.isEmpty())
        assertEquals(1, errors.size)
    }

    @Test
    fun `a deleted car leaves with its records`() = runTest {
        val cars = MutableStateFlow(listOf(bmw, ford))
        vehicles.cars = cars
        records.byCar["bmw"] = flowOf(recordOf(bmw))
        records.byCar["ford"] = flowOf(recordOf(ford))
        val garage = garage()
        cars.value = listOf(ford)
        assertEquals(listOf(ford), garage.uiState.value.vehicles)
        assertEquals(setOf("ford"), garage.uiState.value.records.keys)
    }
}

private class FakeVehicles : VehicleRepository {
    var known: List<Vehicle>? = null
    var cars: Flow<List<Vehicle>> = emptyFlow()

    override fun knownVehicles(): List<Vehicle>? = known
    override fun knownVehicle(id: String): Vehicle? = known?.find { it.id == id }
    override fun observeVehicles(): Flow<List<Vehicle>> = cars
    override fun observeVehicle(id: String): Flow<Vehicle?> = emptyFlow()
    override suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle> = Result.success(vehicle)
    override suspend fun deleteVehicle(id: String): Result<Unit> = Result.success(Unit)
}

private class FakeRecords : MaintenanceRepository {
    val byCar = mutableMapOf<String, Flow<List<MaintenanceRecord>>>()

    override fun knownRecord(vehicleId: String, recordId: String): MaintenanceRecord? = null
    override fun observeRecords(vehicleId: String): Flow<List<MaintenanceRecord>> = byCar[vehicleId] ?: emptyFlow()
    override fun observeRecord(vehicleId: String, recordId: String): Flow<MaintenanceRecord?> = emptyFlow()
    override suspend fun loadReceipt(vehicleId: String, recordId: String): Result<String?> = Result.success(null)
    override suspend fun saveRecord(record: MaintenanceRecord): Result<MaintenanceRecord> = Result.success(record)
    override suspend fun deleteRecord(vehicleId: String, recordId: String): Result<Unit> = Result.success(Unit)
}

private object NoSettings : AppSettingsRepository {
    override val selectedVehicleId = MutableStateFlow<String?>(null)
    override val currency = MutableStateFlow("JOD")
    override val appearance = MutableStateFlow(AppearanceMode.System)
    override val serviceIntervals = MutableStateFlow(emptyList<ServiceInterval>())
    override suspend fun selectVehicle(id: String?) = Unit
    override suspend fun setCurrency(code: String) = Unit
    override suspend fun setAppearance(mode: AppearanceMode) = Unit
    override suspend fun setIntervalMonths(id: String, months: Int) = Unit
}

private object NoNavigator : Navigator {
    override val commands: Flow<NavigationCommand> = emptyFlow()
    override fun navigate(key: NavKey, popUpToInclusive: NavKey?) = Unit
    override fun back(from: KClass<out NavKey>) = Unit
    override fun replaceAll(key: NavKey) = Unit
}
