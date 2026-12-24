package com.almudier.mygarage.maintenance.presentation.detail

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.maintenance.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.maintenance.presentation.common.FakeNavigator
import com.almudier.mygarage.maintenance.presentation.detail.MaintenanceDetailContract.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
class MaintenanceDetailViewModelTest {
    private val record = MaintenanceRecord("r1", "car", "2026-10-16", 98000, "Bavaria", 35.0, items = listOf(MaintenanceItem("Engine oil", 30.0, 5.0)))
    private val repository = FakeMaintenanceRepository(flowOf(record))
    private val navigator = FakeNavigator()
    private val snackbar = SnackbarManager()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun page(source: Flow<MaintenanceRecord?> = flowOf(record)): MaintenanceDetailViewModel {
        repository.record = source
        return MaintenanceDetailViewModel(navigator, repository, snackbar).apply { onEvent(Intent.Load("car", "r1")) }
    }

    private fun TestScope.errors(): List<SnackbarEvent> = mutableListOf<SnackbarEvent>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { seen += it } }
    }

    @Test
    fun `cancelling keeps the record`() = runTest {
        val page = page()
        page.onEvent(Intent.AskDelete)
        assertTrue(page.uiState.value.showDelete)
        page.onEvent(Intent.CancelDelete)
        assertFalse(page.uiState.value.showDelete)
        assertTrue(repository.deleted.isEmpty())
        assertEquals(0, navigator.backCount)
    }

    @Test
    fun `confirming deletes the record and leaves the page`() = runTest {
        val page = page()
        page.onEvent(Intent.AskDelete)
        page.onEvent(Intent.ConfirmDelete)
        assertEquals(listOf("r1"), repository.deleted)
        assertEquals(1, navigator.backCount)
    }

    @Test
    fun `when deleting fails the page stays open with a message`() = runTest {
        repository.deleteResult = Result.failure(NetworkException(NetworkError.NoConnection))
        val errors = errors()
        val page = page()
        page.onEvent(Intent.ConfirmDelete)
        assertEquals(0, navigator.backCount)
        assertEquals(record, page.uiState.value.record)
        assertFalse(page.uiState.value.isDeleting)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a record seen before shows before the first answer`() = runTest {
        repository.known = record
        val state = page(emptyFlow()).uiState.value
        assertTrue(state.hasRecord)
        assertEquals(record, state.record)
    }

    @Test
    fun `the page says so when the record can't be read or is gone`() = runTest {
        val errors = errors()
        val failed = page(flow { throw NetworkException(NetworkError.NoConnection) }).uiState.value
        assertFalse(failed.isLoading)
        assertTrue(failed.loadFailed)
        assertFalse(failed.hasRecord)
        assertEquals(1, errors.size)

        val gone = page(flowOf(null)).uiState.value
        assertFalse(gone.isLoading)
        assertTrue(gone.loadFailed)
        assertFalse(gone.hasRecord)
    }

    @Test
    fun `trying again shows the record`() = runTest {
        val page = page(flow { throw NetworkException(NetworkError.NoConnection) })
        repository.record = flowOf(record)

        page.onEvent(Intent.Retry)

        val state = page.uiState.value
        assertFalse(state.loadFailed)
        assertFalse(state.isLoading)
        assertTrue(state.hasRecord)
        assertEquals(record, state.record)
    }

    @Test
    fun `a failure after the record was shown keeps it`() = runTest {
        val errors = errors()
        val state = page(flow {
            emit(record)
            throw NetworkException(NetworkError.NoConnection)
        }).uiState.value
        assertTrue(state.hasRecord)
        assertFalse(state.loadFailed)
        assertEquals(1, errors.size)
    }
}
