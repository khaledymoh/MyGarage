package com.almudier.mygarage.maintenance.presentation.form

import com.almudier.mygarage.core.domain.network.NetworkError
import com.almudier.mygarage.core.domain.network.NetworkException
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarEvent
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.maintenance.presentation.common.FakeMaintenanceRepository
import com.almudier.mygarage.maintenance.presentation.common.FakeNavigator
import com.almudier.mygarage.maintenance.presentation.common.FakeServiceRepository
import com.almudier.mygarage.maintenance.presentation.form.MaintenanceFormContract.Intent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceFormViewModelTest {
    private val repository = FakeMaintenanceRepository()
    private val services = FakeServiceRepository(listOf("Engine oil"))
    private val navigator = FakeNavigator()
    private val snackbar = SnackbarManager()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newForm() = MaintenanceFormViewModel(navigator, repository, snackbar, services).apply {
        onEvent(Intent.Load("car", recordId = null))
    }

    private fun MaintenanceFormViewModel.fillFirstItem() {
        onEvent(Intent.UpdateItem(0, "service", "Brake pads"))
        onEvent(Intent.UpdateItem(0, "cost", "30"))
        onEvent(Intent.UpdateItem(0, "labor", "5"))
    }

    private fun TestScope.errors(): List<SnackbarEvent> = mutableListOf<SnackbarEvent>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { snackbar.events.collect { seen += it } }
    }

    @Test
    fun `saving with something missing marks it and saves nothing`() = runTest {
        val form = newForm()
        var refused = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { form.uiEffect.collect { refused++ } }
        assertFalse(form.uiState.value.showMissing)

        form.onEvent(Intent.Save)

        assertTrue(form.uiState.value.showMissing)
        assertEquals(listOf(FormField.Service(0), FormField.Cost(0)), form.uiState.value.missing)
        assertEquals(1, refused)
        assertTrue(repository.saved.isEmpty())
        assertEquals(0, navigator.backCount)
    }

    @Test
    fun `filling a marked field clears only its mark`() = runTest {
        val form = newForm()
        form.onEvent(Intent.Save)
        form.onEvent(Intent.UpdateItem(0, "service", "Brake pads"))
        assertEquals(listOf(FormField.Cost(0)), form.uiState.value.missing)
    }

    @Test
    fun `an item added after everything was fixed starts unmarked`() = runTest {
        val form = newForm()
        form.onEvent(Intent.Save)
        form.fillFirstItem()
        form.onEvent(Intent.AddItem)
        assertFalse(form.uiState.value.showMissing)
    }

    @Test
    fun `removing an item keeps the identity of the others`() = runTest {
        val form = newForm()
        form.onEvent(Intent.AddItem)
        form.onEvent(Intent.AddItem)
        val ids = form.uiState.value.items.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        form.onEvent(Intent.RemoveItem(1))
        assertEquals(listOf(ids[0], ids[2]), form.uiState.value.items.map { it.id })
    }

    @Test
    fun `saving stores the record, remembers new services and closes`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.Update("mileage", "98,000"))
        form.onEvent(Intent.Update("workshop", " Bavaria "))
        assertEquals(35.0, form.uiState.value.totalCost, 0.0)

        form.onEvent(Intent.Save)

        val saved = repository.saved.single()
        assertEquals("car", saved.vehicleId)
        assertEquals(98000, saved.mileage)
        assertEquals("Bavaria", saved.workshop)
        assertEquals(35.0, saved.totalCost!!, 0.0)
        assertEquals(listOf(MaintenanceItem("Brake pads", 30.0, 5.0)), saved.items)
        assertEquals(listOf("Brake pads"), services.added)
        assertEquals(1, navigator.backCount)
    }

    @Test
    fun `an upgrade is saved without the mileage typed before the type changed`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.Update("mileage", "98000"))
        form.onEvent(Intent.SetType(RecordType.Upgrade))
        form.onEvent(Intent.Save)
        assertEquals(0, repository.saved.single().mileage)
    }

    @Test
    fun `labor typed before switching to detailing is neither counted nor saved`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.SetType(RecordType.Detailing))
        assertEquals(30.0, form.uiState.value.totalCost, 0.0)

        form.onEvent(Intent.Save)

        val saved = repository.saved.single()
        assertEquals(30.0, saved.totalCost!!, 0.0)
        assertEquals(listOf(MaintenanceItem("Brake pads", 30.0, 0.0)), saved.items)
    }

    @Test
    fun `switching back from detailing brings the labor back`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.SetType(RecordType.Detailing))
        form.onEvent(Intent.SetType(RecordType.Maintenance))
        assertEquals("5", form.uiState.value.items.single().laborCost)
        assertEquals(35.0, form.uiState.value.totalCost, 0.0)
    }

    @Test
    fun `an old detailing record with labor keeps its total`() = runTest {
        val record = MaintenanceRecord(
            "r1", "car", "2026-10-16", 0, "", 0.3,
            items = listOf(MaintenanceItem("Car wash", 0.1, 0.2)), type = RecordType.Detailing,
        )
        repository.record = flowOf(record)
        val form = MaintenanceFormViewModel(navigator, repository, snackbar, services)
        form.onEvent(Intent.Load("car", "r1"))
        assertEquals("0.3", form.uiState.value.items.single().cost)
        assertEquals("", form.uiState.value.items.single().laborCost)
        assertEquals(0.3, form.uiState.value.totalCost, 0.0)

        form.onEvent(Intent.Save)

        assertEquals(record.copy(items = listOf(MaintenanceItem("Car wash", 0.3))), repository.saved.single())
    }

    @Test
    fun `when saving fails the form stays open with everything typed`() = runTest {
        repository.saveResult = Result.failure(NetworkException(NetworkError.NoConnection))
        val errors = errors()
        val form = newForm()
        form.fillFirstItem()
        val typed = form.uiState.value

        form.onEvent(Intent.Save)

        assertEquals(typed, form.uiState.value)
        assertEquals(0, navigator.backCount)
        assertEquals(1, errors.size)
        assertTrue(services.added.isEmpty())
    }

    @Test
    fun `editing loads the record and saves it under the same id`() = runTest {
        val record = MaintenanceRecord(
            "r1", "car", "2026-10-16", 98000, "Bavaria", 35.0, "Notes",
            items = listOf(MaintenanceItem("Engine oil", 30.0, 5.0), MaintenanceItem("Air filter", 12.5)),
        )
        repository.record = flowOf(record)
        val form = MaintenanceFormViewModel(navigator, repository, snackbar, services)
        form.onEvent(Intent.Load("car", "r1"))
        assertEquals(listOf("30", "12.5"), form.uiState.value.items.map { it.cost })
        assertEquals(2, form.uiState.value.items.map { it.id }.toSet().size)

        form.onEvent(Intent.Save)

        assertEquals(record.copy(totalCost = 47.5), repository.saved.single())
    }

    private val noConnection = NetworkException(NetworkError.NoConnection)
    private val stored = MaintenanceRecord(
        "r1", "car", "2026-10-16", 98000, "Bavaria", 30.0,
        items = listOf(MaintenanceItem("Engine oil", 30.0)), hasReceipt = true,
    )

    private fun editForm() = MaintenanceFormViewModel(navigator, repository, snackbar, services).apply { onEvent(Intent.Load("car", "r1")) }

    /** Fills every field, so that only the failed load can stop the form from saving. */
    private fun MaintenanceFormViewModel.fillAndSave() {
        onEvent(Intent.Update("date", "2026-12-01"))
        fillFirstItem()
        onEvent(Intent.Save)
    }

    @Test
    fun `a record that couldn't be loaded can't be saved over`() = runTest {
        val errors = errors()
        repository.record = flow { throw noConnection }
        val form = editForm()
        assertTrue(form.uiState.value.loadFailed)
        assertFalse(form.uiState.value.isLoading)

        form.fillAndSave()

        assertTrue(form.uiState.value.missing.isEmpty())
        assertFalse(form.uiState.value.canSave)
        assertTrue(repository.saved.isEmpty())
        assertEquals(0, navigator.backCount)
        assertEquals(1, errors.size)
    }

    @Test
    fun `a record that no longer exists can't be saved over`() = runTest {
        repository.record = flowOf(null)
        val form = editForm()
        assertTrue(form.uiState.value.loadFailed)

        form.fillAndSave()

        assertFalse(form.uiState.value.canSave)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `nothing can be saved while the record loads`() = runTest {
        repository.record = flow { awaitCancellation() }
        val form = editForm()
        form.fillAndSave()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `trying again loads the record and saves it under the same id`() = runTest {
        repository.record = flow { throw noConnection }
        val form = editForm()
        form.onEvent(Intent.Retry)
        assertTrue(form.uiState.value.loadFailed)

        repository.record = flowOf(stored)
        form.onEvent(Intent.Retry)

        assertFalse(form.uiState.value.loadFailed)
        assertFalse(form.uiState.value.isLoading)
        form.onEvent(Intent.Save)
        assertEquals(stored, repository.saved.single().copy(receipt = null))
    }

    @Test
    fun `loading the same record again keeps the failure and the retry`() = runTest {
        repository.record = flow { throw noConnection }
        val form = editForm()
        form.onEvent(Intent.Load("car", "r1"))
        assertTrue(form.uiState.value.loadFailed)

        repository.record = flowOf(stored)
        form.onEvent(Intent.Retry)
        assertEquals("Bavaria", form.uiState.value.workshop)
    }

    @Test
    fun `saving before the receipt loaded keeps it`() = runTest {
        repository.record = flowOf(stored)
        repository.receipt = { awaitCancellation() }
        val form = editForm()
        assertTrue(form.uiState.value.hasUnloadedReceipt)
        assertNull(form.uiState.value.receipt)

        form.onEvent(Intent.Save)

        assertKeepsStoredReceipt(repository.saved.single())
    }

    @Test
    fun `saving after the receipt failed to load keeps it`() = runTest {
        repository.record = flowOf(stored)
        repository.receipt = { Result.failure(noConnection) }
        val form = editForm()
        assertTrue(form.uiState.value.hasUnloadedReceipt)

        form.onEvent(Intent.Save)

        assertKeepsStoredReceipt(repository.saved.single())
    }

    /** The repository deletes the stored receipt only when `hasReceipt` is false, and replaces it only when `receipt` is set. */
    private fun assertKeepsStoredReceipt(saved: MaintenanceRecord) {
        assertTrue(saved.hasReceipt)
        assertNull(saved.receipt)
    }

    @Test
    fun `a loaded receipt is shown and stays when saving`() = runTest {
        repository.record = flowOf(stored)
        val form = editForm()
        assertEquals("data:receipt", form.uiState.value.receipt)
        assertFalse(form.uiState.value.hasUnloadedReceipt)

        form.onEvent(Intent.Save)

        assertTrue(repository.saved.single().hasReceipt)
    }

    @Test
    fun `removing the receipt removes it, even when it arrives later`() = runTest {
        val late = CompletableDeferred<Result<String?>>()
        repository.record = flowOf(stored)
        repository.receipt = { late.await() }
        val form = editForm()

        form.onEvent(Intent.SetReceipt(null))
        late.complete(Result.success("data:receipt"))
        form.onEvent(Intent.Save)

        assertFalse(repository.saved.single().hasReceipt)
        assertNull(repository.saved.single().receipt)
    }

    @Test
    fun `removing a loaded receipt removes it`() = runTest {
        repository.record = flowOf(stored)
        val form = editForm()
        form.onEvent(Intent.SetReceipt(null))
        form.onEvent(Intent.Save)
        assertFalse(repository.saved.single().hasReceipt)
    }

    @Test
    fun `a receipt that arrives late doesn't replace a picked one`() = runTest {
        val late = CompletableDeferred<Result<String?>>()
        repository.record = flowOf(stored)
        repository.receipt = { late.await() }
        val form = editForm()

        form.onEvent(Intent.SetReceipt("content://picked"))
        late.complete(Result.success("data:receipt"))

        assertEquals("content://picked", form.uiState.value.receipt)
        form.onEvent(Intent.Save)
        assertEquals("content://picked", repository.saved.single().receipt)
    }

    @Test
    fun `a record without a receipt is saved without one`() = runTest {
        repository.record = flowOf(stored.copy(hasReceipt = false))
        val form = editForm()
        assertFalse(form.uiState.value.hasUnloadedReceipt)
        form.onEvent(Intent.Save)
        assertFalse(repository.saved.single().hasReceipt)
    }

    private fun detailing(date: String, service: String, cost: Double, place: String) =
        MaintenanceRecord(date, "car", date, 0, place, cost, items = listOf(MaintenanceItem(service, cost)), type = RecordType.Detailing)

    private val logged = listOf(
        detailing("2026-10-14", "Wax", 40.0, "Wax place"),
        detailing("2026-10-12", "Car wash", 5.0, "Shine Car Wash"),
        detailing("2026-09-06", "Car wash", 17.0, "Old place"),
    )

    private fun detailingForm() = newForm().apply { onEvent(Intent.SetType(RecordType.Detailing)) }

    private fun MaintenanceFormViewModel.assertForm(service: String, cost: String, place: String) {
        val state = uiState.value
        assertEquals(listOf(service, cost, place), listOf(state.items.first().service, state.items.first().cost, state.workshop))
    }

    @Test
    fun `a quick pick fills in the last cost and place`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.assertForm("Car wash", "5", "Shine Car Wash")
        assertEquals(5.0, form.uiState.value.totalCost, 0.0)
    }

    @Test
    fun `a quick pick keeps what was typed before it`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.UpdateItem(0, "cost", "8"))
        form.onEvent(Intent.Preset("Car wash"))
        form.assertForm("Car wash", "8", "Shine Car Wash")

        val other = detailingForm()
        other.onEvent(Intent.Update("workshop", "Home"))
        other.onEvent(Intent.Preset("Car wash"))
        other.assertForm("Car wash", "5", "Home")
    }

    @Test
    fun `another quick pick replaces what the first filled in`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.onEvent(Intent.Preset("Wax"))
        form.assertForm("Wax", "40", "Wax place")
    }

    @Test
    fun `a quick pick that was never logged clears what another filled in`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.onEvent(Intent.Preset("Polish"))
        form.assertForm("Polish", "", "")
    }

    @Test
    fun `another quick pick keeps a filled-in value the user changed, even when changed back`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.onEvent(Intent.UpdateItem(0, "cost", "50"))
        form.onEvent(Intent.UpdateItem(0, "cost", "5"))
        form.onEvent(Intent.Preset("Wax"))
        form.assertForm("Wax", "5", "Wax place")
        form.onEvent(Intent.Preset("Polish"))
        form.assertForm("Polish", "5", "")
    }

    @Test
    fun `switching to maintenance or upgrade takes out only what was filled in`() = runTest {
        repository.records = flowOf(logged)
        listOf(RecordType.Maintenance, RecordType.Upgrade).forEach { type ->
            val form = detailingForm()
            form.onEvent(Intent.Preset("Car wash"))
            form.onEvent(Intent.SetType(type))
            form.assertForm("Car wash", "", "")

            val typed = detailingForm()
            typed.onEvent(Intent.Preset("Car wash"))
            typed.onEvent(Intent.Update("workshop", "Home"))
            typed.onEvent(Intent.SetType(type))
            typed.assertForm("Car wash", "", "Home")
        }
    }

    @Test
    fun `removing the filled-in item leaves the cost of the next one alone`() = runTest {
        repository.records = flowOf(logged)
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.onEvent(Intent.AddItem)
        form.onEvent(Intent.UpdateItem(1, "cost", "12"))
        form.onEvent(Intent.RemoveItem(0))
        form.onEvent(Intent.Preset("Wax"))
        form.assertForm("Wax", "12", "Wax place")
    }

    @Test
    fun `a quick pick in a saved record changes only the service`() = runTest {
        repository.records = flowOf(logged)
        repository.record = flowOf(detailing("2026-10-01", "Polish", 60.0, ""))
        val form = editForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.assertForm("Car wash", "60", "")
    }

    @Test
    fun `records that arrive after the quick pick are filled in then`() = runTest {
        val late = CompletableDeferred<List<MaintenanceRecord>>()
        repository.records = flow { emit(late.await()) }
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.assertForm("Car wash", "", "")
        form.onEvent(Intent.UpdateItem(0, "cost", "8"))

        late.complete(logged)

        form.assertForm("Car wash", "8", "Shine Car Wash")
    }

    @Test
    fun `records that arrive after the type or service changed fill in nothing`() = runTest {
        val late = CompletableDeferred<List<MaintenanceRecord>>()
        repository.records = flow { emit(late.await()) }
        val otherType = detailingForm()
        otherType.onEvent(Intent.Preset("Car wash"))
        otherType.onEvent(Intent.SetType(RecordType.Maintenance))
        val otherService = detailingForm()
        otherService.onEvent(Intent.Preset("Car wash"))
        otherService.onEvent(Intent.UpdateItem(0, "service", "Ceramic coating"))

        late.complete(logged)

        otherType.assertForm("Car wash", "", "")
        otherService.assertForm("Ceramic coating", "", "")
    }

    @Test
    fun `when the records can't be read a quick pick fills in only the service and says nothing`() = runTest {
        val errors = errors()
        repository.records = flow { throw noConnection }
        val form = detailingForm()
        form.onEvent(Intent.Preset("Car wash"))
        form.assertForm("Car wash", "", "")
        assertTrue(errors.isEmpty())
    }

    /** Goes back and tells whether the form asked instead of closing. */
    private fun MaintenanceFormViewModel.asksOnBack(): Boolean {
        val closed = navigator.backCount
        onEvent(Intent.Back)
        val asks = uiState.value.isAskingToDiscard
        assertEquals(if (asks) closed else closed + 1, navigator.backCount)
        return asks
    }

    @Test
    fun `an untouched new record closes at once`() = runTest {
        repository.records = flowOf(logged)
        assertFalse(newForm().asksOnBack())
        assertFalse(detailingForm().apply { onEvent(Intent.AddItem) }.asksOnBack())
    }

    @Test
    fun `keep editing leaves everything as it was`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        val typed = form.uiState.value

        assertTrue(form.asksOnBack())
        form.onEvent(Intent.KeepEditing)

        assertEquals(typed, form.uiState.value)
        assertEquals(0, navigator.backCount)
        assertTrue(form.asksOnBack())
    }

    @Test
    fun `discard closes without saving and doesn't ask again`() = runTest {
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.Back)
        form.onEvent(Intent.Discard)

        assertEquals(1, navigator.backCount)
        assertTrue(repository.saved.isEmpty())
        assertFalse(form.uiState.value.isAskingToDiscard)
        assertFalse(form.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `something typed and removed again is no change`() = runTest {
        val form = newForm()
        form.onEvent(Intent.UpdateItem(0, "cost", "30"))
        form.onEvent(Intent.UpdateItem(0, "cost", ""))
        assertFalse(form.asksOnBack())
    }

    @Test
    fun `a quick pick is a change`() = runTest {
        repository.records = flowOf(logged)
        assertTrue(detailingForm().apply { onEvent(Intent.Preset("Car wash")) }.asksOnBack())
    }

    @Test
    fun `an edited record asks only when it differs from the saved one`() = runTest {
        repository.record = flowOf(stored)
        assertFalse(editForm().asksOnBack())

        val form = editForm()
        form.onEvent(Intent.SetType(RecordType.Upgrade))
        assertTrue(form.asksOnBack())
        form.onEvent(Intent.KeepEditing)
        form.onEvent(Intent.SetType(RecordType.Maintenance))
        assertFalse(form.asksOnBack())
    }

    @Test
    fun `a stored receipt that arrives later is no change, a picked or removed one is`() = runTest {
        val late = CompletableDeferred<Result<String?>>()
        repository.record = flowOf(stored)
        repository.receipt = { late.await() }
        val untouched = editForm()
        val picked = editForm().apply { onEvent(Intent.SetReceipt("content://picked")) }
        val removed = editForm().apply { onEvent(Intent.SetReceipt(null)) }
        assertFalse(untouched.uiState.value.hasUnsavedChanges)

        late.complete(Result.success("data:receipt"))

        assertEquals("data:receipt", untouched.uiState.value.receipt)
        assertFalse(untouched.asksOnBack())
        assertTrue(picked.asksOnBack())
        assertTrue(removed.asksOnBack())
    }

    @Test
    fun `a record that is loading or couldn't be loaded closes at once`() = runTest {
        repository.record = flow { awaitCancellation() }
        assertFalse(editForm().asksOnBack())
        repository.record = flow { throw noConnection }
        assertFalse(editForm().asksOnBack())
    }

    @Test
    fun `a record loaded by trying again asks only after a change`() = runTest {
        repository.record = flow { throw noConnection }
        val form = editForm()
        repository.record = flowOf(stored)
        form.onEvent(Intent.Retry)
        assertFalse(form.uiState.value.hasUnsavedChanges)
        form.onEvent(Intent.Update("notes", "Note"))
        assertTrue(form.asksOnBack())
    }

    @Test
    fun `a save that succeeds closes the form with the question open`() = runTest {
        val saving = CompletableDeferred<Unit>()
        repository.beforeSaveEnds = { saving.await() }
        val form = newForm()
        form.fillFirstItem()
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
        repository.beforeSaveEnds = { saving.await() }
        repository.saveResult = Result.failure(noConnection)
        val form = newForm()
        form.fillFirstItem()
        form.onEvent(Intent.Save)
        form.onEvent(Intent.Back)

        saving.complete(Unit)

        assertTrue(form.uiState.value.isAskingToDiscard)
        assertTrue(form.uiState.value.hasUnsavedChanges)
        assertEquals(0, navigator.backCount)
    }
}
