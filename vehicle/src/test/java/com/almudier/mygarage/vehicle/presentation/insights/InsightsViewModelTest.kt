package com.almudier.mygarage.vehicle.presentation.insights

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.common.FailingRecords
import com.almudier.mygarage.vehicle.presentation.common.FakeAppSettings
import com.almudier.mygarage.vehicle.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.vehicle.presentation.common.FakeNavigator
import com.almudier.mygarage.vehicle.presentation.common.FakeVehicleRepository
import com.almudier.mygarage.vehicle.presentation.insights.InsightsContract.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class InsightsViewModelTest {
    private val car = Vehicle("car", "BMW", "330e", 2020, "M Sport", 48000, "", color = "White")
    private val record = MaintenanceRecord("r", "car", "2026-10-12", 48600, "", 50.0, items = emptyList())
    private val noConnection = NetworkException(NetworkError.NoConnection)
    private val records = FailingRecords(Result.failure(noConnection))
    private val snackbar = SnackbarManager()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): InsightsViewModel {
        val navigator = FakeNavigator()
        val settings = FakeAppSettings()
        val loader = CarRecordsLoader(FakeVehicleRepository(car), FakeMaintenanceRepository(records.flow), settings, navigator)
        return InsightsViewModel(navigator, loader, snackbar).apply { onEvent(Intent.Load("car")) }
    }

    private fun TestScope.errors(): List<SnackbarEvent> = mutableListOf<SnackbarEvent>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { seen += it } }
    }

    @Test
    fun `a failure before any records ends loading and says so`() = runTest {
        val errors = errors()
        val state = viewModel().uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.loadFailed)
        assertEquals(1, errors.size)
    }

    @Test
    fun `trying again shows the records`() = runTest {
        val viewModel = viewModel()
        records.answer = Result.success(listOf(record))

        viewModel.onEvent(Intent.Retry)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.loadFailed)
        assertEquals(listOf(record), state.records)
    }

    @Test
    fun `trying again can fail again`() = runTest {
        val errors = errors()
        val viewModel = viewModel()
        viewModel.onEvent(Intent.Retry)
        assertTrue(viewModel.uiState.value.loadFailed)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(2, errors.size)
    }

    @Test
    fun `a failure after records were shown keeps them`() = runTest {
        val errors = errors()
        records.answer = Result.success(listOf(record))
        val viewModel = viewModel()
        val shown = viewModel.uiState.value

        records.fail(noConnection)

        assertEquals(shown, viewModel.uiState.value)
        assertEquals(listOf(record), shown.records)
        assertEquals(1, errors.size)
    }
}
