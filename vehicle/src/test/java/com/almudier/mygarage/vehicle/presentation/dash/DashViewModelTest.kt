package com.almudier.mygarage.vehicle.presentation.dash

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.testing.MainDispatcherRule
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.common.FailingRecords
import com.almudier.mygarage.vehicle.presentation.common.FakeAppSettings
import com.almudier.mygarage.vehicle.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.vehicle.presentation.common.FakeNavigator
import com.almudier.mygarage.vehicle.presentation.common.FakeVehicleRepository
import com.almudier.mygarage.vehicle.presentation.common.LogRequests
import com.almudier.mygarage.vehicle.presentation.dash.DashContract.Effect
import com.almudier.mygarage.vehicle.presentation.dash.DashContract.Intent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashViewModelTest {
    private val car = Vehicle("car", "BMW", "330e", 2020, "M Sport", 48000, "", color = "White")
    private val record = MaintenanceRecord("r", "car", "2026-10-12", 48600, "", 50.0, items = emptyList())
    private val noConnection = NetworkException(NetworkError.NoConnection)
    private val records = FailingRecords(Result.failure(noConnection))
    private val snackbar = SnackbarManager()
    private val requests = LogRequests()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(): DashViewModel {
        val navigator = FakeNavigator()
        val settings = FakeAppSettings()
        val loader = CarRecordsLoader(FakeVehicleRepository(car), FakeMaintenanceRepository(records.flow), settings, navigator)
        return DashViewModel(navigator, loader, snackbar, requests, settings).apply { onEvent(Intent.Load("car")) }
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

    @Test
    fun `opening the log asks it for that type and shows it`() = runTest {
        val viewModel = viewModel()
        val effects = mutableListOf<Effect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.collect { effects += it } }

        viewModel.onEvent(Intent.OpenLog(RecordType.DETAILING))

        assertEquals(listOf<Effect>(Effect.ShowLog), effects)
        assertEquals(RecordType.DETAILING, requests.take("car").first())
    }

    @Test
    fun `the last of two quick taps counts`() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(Intent.OpenLog(RecordType.DETAILING))
        viewModel.onEvent(Intent.OpenLog(RecordType.UPGRADE))

        assertEquals(RecordType.UPGRADE, requests.take("car").first())
    }
}
