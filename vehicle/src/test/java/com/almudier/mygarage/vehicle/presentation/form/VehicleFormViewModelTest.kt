package com.almudier.mygarage.vehicle.presentation.form

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.vehicle.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.vehicle.presentation.common.FakeNavigator
import com.almudier.mygarage.vehicle.presentation.common.FakeVehicleRepository
import com.almudier.mygarage.vehicle.presentation.form.VehicleFormContract.Intent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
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
class VehicleFormViewModelTest {
    private val car = Vehicle("car", "BMW", "330e", 2020, "M Sport", 48000, "21-88330", color = "White")
    private val vehicles = FakeVehicleRepository(car)
    private val maintenance = FakeMaintenanceRepository(flowOf(listOf(MaintenanceRecord("r", "car", "2026-10-12", 48600, "", 50.0, items = emptyList()))))
    private val navigator = FakeNavigator()
    private val snackbar = SnackbarManager()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun form(id: String? = null) =
        VehicleFormViewModel(navigator, vehicles, maintenance, snackbar).apply { onEvent(Intent.Load(id)) }

    private fun VehicleFormViewModel.fill() {
        onEvent(Intent.Update("manufacturer", " Ford "))
        onEvent(Intent.Update("model", "Fusion"))
        onEvent(Intent.Update("year", "2017"))
        onEvent(Intent.Update("mileage", "142,350"))
    }

    @Test
    fun `saving with something missing marks it and saves nothing`() = runTest {
        val form = form()
        var refused = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { form.uiEffect.collect { refused++ } }
        assertFalse(form.uiState.value.showInvalid)

        form.onEvent(Intent.Update("model", "Fusion"))
        form.onEvent(Intent.Save)

        assertTrue(form.uiState.value.showInvalid)
        assertEquals(listOf(VehicleField.Manufacturer, VehicleField.Year, VehicleField.Mileage), form.uiState.value.invalid)
        assertEquals(1, refused)
        assertTrue(vehicles.saved.isEmpty())
        assertEquals(0, navigator.backCount)
    }

    @Test
    fun `a new car is saved as typed and the form closes`() = runTest {
        val form = form()
        form.fill()
        form.onEvent(Intent.Save)
        assertEquals(Vehicle("", "Ford", "Fusion", 2017, "", 142350, "", color = ""), vehicles.saved.single())
        assertEquals(1, navigator.backCount)
        assertFalse(form.uiState.value.isSaving)
    }

    @Test
    fun `an edited car starts from the mileage of its latest service and can't go below it`() = runTest {
        val form = form("car")
        assertEquals("48600", form.uiState.value.mileage)

        form.onEvent(Intent.Update("mileage", "48000"))
        assertTrue(form.uiState.value.isMileageBelowLatestService)
        form.onEvent(Intent.Save)
        assertTrue(vehicles.saved.isEmpty())

        form.onEvent(Intent.Update("mileage", "48600"))
        form.onEvent(Intent.Save)
        assertEquals(car.copy(mileage = 48600), vehicles.saved.single())
    }

    @Test
    fun `when saving fails the form stays open with everything typed`() = runTest {
        vehicles.saveResult = Result.failure(NetworkException(NetworkError.NoConnection))
        val errors = mutableListOf<SnackbarEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { errors += it } }
        val form = form()
        form.fill()
        val typed = form.uiState.value

        form.onEvent(Intent.Save)

        assertEquals(typed, form.uiState.value)
        assertEquals(1, errors.size)
        assertEquals(0, navigator.backCount)
    }

    private val noConnection = NetworkException(NetworkError.NoConnection)

    @Test
    fun `a car that couldn't be loaded can't be saved over`() = runTest {
        val errors = mutableListOf<SnackbarEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { errors += it } }
        vehicles.source = flow { throw noConnection }
        val form = form("car")
        assertTrue(form.uiState.value.loadFailed)
        assertFalse(form.uiState.value.isLoading)

        form.fill()
        form.onEvent(Intent.Save)

        assertTrue(form.uiState.value.invalid.isEmpty())
        assertFalse(form.uiState.value.canSave)
        assertTrue(vehicles.saved.isEmpty())
        assertEquals(0, navigator.backCount)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a car that no longer exists can't be saved over`() = runTest {
        vehicles.source = flowOf(null)
        val form = form("car")
        assertTrue(form.uiState.value.loadFailed)

        form.fill()
        form.onEvent(Intent.Save)

        assertFalse(form.uiState.value.canSave)
        assertTrue(vehicles.saved.isEmpty())
    }

    @Test
    fun `trying again loads the car and saves it under the same id`() = runTest {
        vehicles.source = flow { throw noConnection }
        val form = form("car")
        form.onEvent(Intent.Retry)
        assertTrue(form.uiState.value.loadFailed)

        vehicles.source = null
        form.onEvent(Intent.Retry)

        assertFalse(form.uiState.value.loadFailed)
        assertFalse(form.uiState.value.isLoading)
        form.onEvent(Intent.Save)
        assertEquals(car.copy(mileage = 48600), vehicles.saved.single())
    }

    @Test
    fun `loading the same car again keeps the failure and the retry`() = runTest {
        vehicles.source = flow { throw noConnection }
        val form = form("car")
        form.onEvent(Intent.Load("car"))
        assertTrue(form.uiState.value.loadFailed)

        vehicles.source = null
        form.onEvent(Intent.Retry)
        assertEquals("BMW", form.uiState.value.manufacturer)
    }

    @Test
    fun `a car whose records can't be loaded can still be edited`() = runTest {
        maintenance.records = flow { throw noConnection }
        val form = form("car")
        assertFalse(form.uiState.value.loadFailed)
        assertEquals("48000", form.uiState.value.mileage)
        assertTrue(form.uiState.value.canSave)
    }

    /** Goes back and tells whether the form asked instead of closing. */
    private fun VehicleFormViewModel.asksOnBack(): Boolean {
        val closed = navigator.backCount
        onEvent(Intent.Back)
        val asks = uiState.value.isAskingToDiscard
        assertEquals(if (asks) closed else closed + 1, navigator.backCount)
        return asks
    }

    @Test
    fun `an untouched car closes at once, also when the app raised its mileage`() = runTest {
        assertFalse(form().asksOnBack())
        val form = form("car")
        assertEquals("48600", form.uiState.value.mileage)
        assertFalse(form.asksOnBack())
    }

    @Test
    fun `a change asks, and undoing it closes at once`() = runTest {
        val form = form("car")
        form.onEvent(Intent.Update("model", "330i"))
        assertTrue(form.asksOnBack())
        form.onEvent(Intent.KeepEditing)
        assertEquals("330i", form.uiState.value.model)
        form.onEvent(Intent.Update("model", "330e"))
        assertFalse(form.asksOnBack())
    }

    @Test
    fun `a photo picked and removed again is no change`() = runTest {
        val form = form()
        form.onEvent(Intent.Update("photoUri", "content://picked"))
        assertTrue(form.asksOnBack())
        form.onEvent(Intent.KeepEditing)
        form.onEvent(Intent.Update("photoUri", ""))
        assertFalse(form.asksOnBack())
    }

    @Test
    fun `discard closes without saving and doesn't ask again`() = runTest {
        val form = form()
        form.fill()
        form.onEvent(Intent.Back)
        form.onEvent(Intent.Discard)
        assertEquals(1, navigator.backCount)
        assertTrue(vehicles.saved.isEmpty())
        assertFalse(form.uiState.value.isAskingToDiscard)
        assertFalse(form.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `a car that is loading or couldn't be loaded closes at once`() = runTest {
        vehicles.source = flow { awaitCancellation() }
        assertFalse(form("car").asksOnBack())
        vehicles.source = flow { throw noConnection }
        assertFalse(form("car").asksOnBack())
    }

    @Test
    fun `a save that succeeds closes the form with the question open`() = runTest {
        val saving = CompletableDeferred<Unit>()
        vehicles.beforeSaveEnds = { saving.await() }
        val form = form()
        form.fill()
        form.onEvent(Intent.Save)
        assertTrue(form.asksOnBack())

        saving.complete(Unit)

        assertEquals(1, navigator.backCount)
        assertFalse(form.uiState.value.isAskingToDiscard)
        assertFalse(form.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `a save that fails leaves the question open`() = runTest {
        val saving = CompletableDeferred<Unit>()
        vehicles.beforeSaveEnds = { saving.await() }
        vehicles.saveResult = Result.failure(noConnection)
        val form = form()
        form.fill()
        form.onEvent(Intent.Save)
        form.onEvent(Intent.Back)

        saving.complete(Unit)

        assertTrue(form.uiState.value.isAskingToDiscard)
        assertEquals(0, navigator.backCount)
    }
}
