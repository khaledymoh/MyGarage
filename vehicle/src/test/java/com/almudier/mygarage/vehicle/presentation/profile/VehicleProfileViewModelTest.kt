package com.almudier.mygarage.vehicle.presentation.profile

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.garage.api.GarageRoute
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.common.FakeAppSettings
import com.almudier.mygarage.vehicle.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.vehicle.presentation.common.FakeNavigator
import com.almudier.mygarage.vehicle.presentation.common.FakeVehicleRepository
import com.almudier.mygarage.vehicle.presentation.profile.VehicleProfileContract.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
}
