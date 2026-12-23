package com.almudier.mygarage.vehicle.presentation.profile

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.common.FailingRecords
import com.almudier.mygarage.vehicle.presentation.common.FakeAppSettings
import com.almudier.mygarage.vehicle.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.vehicle.presentation.common.FakeNavigator
import com.almudier.mygarage.vehicle.presentation.common.FakeVehicleRepository
import com.almudier.mygarage.vehicle.presentation.profile.VehicleProfileContract.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleProfileViewModelTest {
    private val car = Vehicle("car", "BMW", "330e", 2020, "M Sport", 48000, "", color = "White")
    private val record = MaintenanceRecord("r", "car", "2026-10-12", 48600, "", 50.0, items = emptyList())
    private val vehicles = FakeVehicleRepository(car)
    private val records = MutableSharedFlow<List<MaintenanceRecord>>(replay = 1)
    private val maintenance = FakeMaintenanceRepository(records)
    private val settings = FakeAppSettings()
    private val navigator = FakeNavigator()
    private val noConnection = NetworkException(NetworkError.NoConnection)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun profile() = VehicleProfileViewModel(
        navigator, CarRecordsLoader(vehicles, maintenance, settings, navigator), vehicles, settings, SnackbarManager(),
    ).apply { onEvent(Intent.Load("car")) }

    @Test
    fun `the car shows before its records, and can only be deleted once they are known`() = runTest {
        val profile = profile()
        assertEquals(car, profile.uiState.value.vehicle)
        assertTrue(profile.uiState.value.isLoading)
        profile.onEvent(Intent.AskDelete)
        assertFalse(profile.uiState.value.showDelete)

        records.emit(listOf(record))
        assertFalse(profile.uiState.value.isLoading)
        assertEquals(48600, profile.uiState.value.vehicle.mileage)
        profile.onEvent(Intent.AskDelete)
        assertTrue(profile.uiState.value.showDelete)
        assertTrue(vehicles.deleted.isEmpty())
    }

    @Test
    fun `deleting forgets the picked car and opens the garage`() = runTest {
        records.emit(emptyList())
        val profile = profile()
        profile.onEvent(Intent.ConfirmDelete)
        assertEquals(listOf("car"), vehicles.deleted)
        assertNull(settings.selectedVehicleId.value)
        assertEquals(listOf(GarageRoute), navigator.replacedWith)
    }

    @Test
    fun `when deleting fails the car stays and keeps updating`() = runTest {
        vehicles.deleteResult = Result.failure(NetworkException(NetworkError.NoConnection))
        records.emit(emptyList())
        val profile = profile()
        profile.onEvent(Intent.ConfirmDelete)
        assertFalse(profile.uiState.value.isDeleting)
        assertTrue(navigator.replacedWith.isEmpty())

        vehicles.car.value = car.copy(color = "Black")
        assertEquals("Black", profile.uiState.value.vehicle.color)
    }

    @Test
    fun `a car that is gone on opening is forgotten and the garage opens`() = runTest {
        records.emit(emptyList())
        vehicles.car.value = null
        profile()
        assertEquals(listOf(GarageRoute), navigator.replacedWith)
        assertNull(settings.selectedVehicleId.value)
    }

    @Test
    fun `a car that goes while shown is forgotten and the garage opens`() = runTest {
        records.emit(emptyList())
        profile()
        assertTrue(navigator.replacedWith.isEmpty())

        vehicles.car.value = null

        assertEquals(listOf(GarageRoute), navigator.replacedWith)
        assertNull(settings.selectedVehicleId.value)
    }

    @Test
    fun `a failed read of the car keeps it picked and shows the failure`() = runTest {
        records.emit(emptyList())
        vehicles.source = flow { throw noConnection }
        val profile = profile()
        assertTrue(profile.uiState.value.loadFailed)
        assertEquals("car", settings.selectedVehicleId.value)
        assertTrue(navigator.replacedWith.isEmpty())
    }

    private fun profileOf(failing: FailingRecords) = VehicleProfileViewModel(
        navigator, CarRecordsLoader(vehicles, FakeMaintenanceRepository(failing.flow), settings, navigator), vehicles, settings, SnackbarManager(),
    ).apply { onEvent(Intent.Load("car")) }

    @Test
    fun `when nothing can be loaded the page says so and the car can't be deleted`() = runTest {
        val profile = profileOf(FailingRecords(Result.failure(noConnection)))
        assertFalse(profile.uiState.value.isLoading)
        assertTrue(profile.uiState.value.loadFailed)
        assertEquals(car, profile.uiState.value.vehicle)

        profile.onEvent(Intent.AskDelete)
        assertFalse(profile.uiState.value.showDelete)
    }

    @Test
    fun `trying again shows the records`() = runTest {
        val failing = FailingRecords(Result.failure(noConnection))
        val profile = profileOf(failing)
        failing.answer = Result.success(listOf(record))

        profile.onEvent(Intent.Retry)

        assertFalse(profile.uiState.value.isLoading)
        assertFalse(profile.uiState.value.loadFailed)
        assertEquals(listOf(record), profile.uiState.value.records)
    }

    @Test
    fun `a failure after records were shown keeps them`() = runTest {
        val failing = FailingRecords(Result.success(listOf(record)))
        val profile = profileOf(failing)
        val shown = profile.uiState.value

        failing.fail(noConnection)

        assertEquals(shown, profile.uiState.value)
        assertEquals(listOf(record), shown.records)
    }

    @Test
    fun `records stay when both deleting and following the car again fail`() = runTest {
        vehicles.deleteResult = Result.failure(noConnection)
        val failing = FailingRecords(Result.success(listOf(record)))
        val profile = profileOf(failing)
        failing.answer = Result.failure(noConnection)

        profile.onEvent(Intent.ConfirmDelete)

        assertFalse(profile.uiState.value.loadFailed)
        assertEquals(listOf(record), profile.uiState.value.records)
    }
}
