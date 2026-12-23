package com.almudier.mygarage.maintenance.presentation.form

import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.maintenance.MaintenanceServiceRepository
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class MaintenanceFormViewModel @Inject constructor(
    private val navigator: Navigator,
    private val maintenanceRepository: MaintenanceRepository,
    private val snackbarManager: SnackbarManager,
    private val serviceRepository: MaintenanceServiceRepository,
) : BaseMviViewModel<MaintenanceFormContract.Intent, MaintenanceFormContract.State, MaintenanceFormContract.Effect>(MaintenanceFormContract.State()) {

    private var loadedKey: Pair<String, String?>? = null
    private var loadJob: Job? = null
    private var lastItemId = 0

    init {
        serviceRepository.observeServices()
            .onEach { services -> setState { copy(services = services) } }
            .catch { }
            .launchIn(viewModelScope)
    }

    override fun onEvent(intent: MaintenanceFormContract.Intent) {
        when (intent) {
            is MaintenanceFormContract.Intent.Load -> load(intent.vehicleId, intent.recordId, intent.type)
            is MaintenanceFormContract.Intent.Update -> setState {
                when (intent.field) {
                    "date" -> copy(date = intent.value)
                    "mileage" -> copy(mileage = intent.value.filter(Char::isDigit))
                    "workshop" -> copy(workshop = intent.value)
                    "notes" -> copy(notes = intent.value)
                    else -> this
                }
            }
            is MaintenanceFormContract.Intent.UpdateItem -> setState {
                copy(
                    items = items.mapIndexed { i, item ->
                        if (i != intent.index) item else when (intent.field) {
                            "service" -> item.copy(service = intent.value)
                            "cost" -> item.copy(cost = intent.value.decimalOnly())
                            "labor" -> item.copy(laborCost = intent.value.decimalOnly())
                            "notes" -> item.copy(notes = intent.value)
                            else -> item
                        }
                    },
                )
            }
            is MaintenanceFormContract.Intent.RemoveItem -> setState {
                copy(items = items.filterIndexed { i, _ -> i != intent.index })
            }
            is MaintenanceFormContract.Intent.SetType -> setState { copy(type = intent.type) }
            is MaintenanceFormContract.Intent.SetReceipt -> setState { copy(receipt = intent.uri, hasUnloadedReceipt = false) }
            is MaintenanceFormContract.Intent.Preset -> setState {
                val first = items.firstOrNull() ?: MaintenanceFormContract.ItemForm()
                copy(items = listOf(first.copy(service = intent.service)) + items.drop(1))
            }
            MaintenanceFormContract.Intent.AddItem -> setState {
                // A new item starts unmarked, unless another field is still waiting to be fixed.
                copy(items = items + MaintenanceFormContract.ItemForm(id = nextItemId()), showMissing = showMissing && missing.isNotEmpty())
            }
            MaintenanceFormContract.Intent.Retry -> retry()
            MaintenanceFormContract.Intent.Back -> navigator.back()
            MaintenanceFormContract.Intent.Save -> save()
        }
    }

    private fun load(vehicleId: String, recordId: String?, type: RecordType?) {
        val key = vehicleId to recordId
        if (loadedKey == key) return
        loadedKey = key
        if (recordId == null) {
            setState { copy(vehicleId = vehicleId, recordId = null, date = LocalDate.now().toString(), type = type ?: RecordType.Maintenance) }
            return
        }
        setState { copy(vehicleId = vehicleId, recordId = recordId) }
        read(vehicleId, recordId)
    }

    private fun retry() {
        val state = uiState.value
        if (state.loadFailed) state.recordId?.let { read(state.vehicleId, it) }
    }

    private fun read(vehicleId: String, recordId: String) {
        loadJob?.cancel()
        setState { copy(isLoading = true, loadFailed = false) }
        loadJob = viewModelScope.launch {
            val record = try {
                maintenanceRepository.observeRecord(vehicleId, recordId).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                snackbarManager.showError(e.toErrorMessageRes())
                null
            }
            if (record == null) {
                setState { copy(isLoading = false, loadFailed = true) }
                return@launch
            }
            setState {
                copy(
                    isLoading = false,
                    date = record.date,
                    mileage = if (record.mileage > 0) record.mileage.toString() else "",
                    workshop = record.workshop,
                    notes = record.notes,
                    type = record.type,
                    hasUnloadedReceipt = record.hasReceipt,
                    items = record.items.map { it.toForm(record.type) }.ifEmpty { listOf(MaintenanceFormContract.ItemForm()) },
                )
            }
            if (record.hasReceipt) loadReceipt(vehicleId, recordId)
        }
    }

    private suspend fun loadReceipt(vehicleId: String, recordId: String) {
        val stored = maintenanceRepository.loadReceipt(vehicleId, recordId).getOrNull() ?: return
        // The user may have picked or removed one in the meantime: theirs stays.
        setState { if (hasUnloadedReceipt) copy(receipt = stored, hasUnloadedReceipt = false) else this }
    }

    private fun save() {
        val state = uiState.value
        if (state.isSaving || state.loadFailed) return
        if (!state.canSave) {
            if (state.isLoading || state.missing.isEmpty()) return
            setState { copy(showMissing = true) }
            sendEffect(MaintenanceFormContract.Effect.SaveRefused)
            return
        }
        val record = MaintenanceRecord(
            id = state.recordId.orEmpty(),
            vehicleId = state.vehicleId,
            date = state.date,
            mileage = if (state.type.tracksMileage) state.mileage.toIntOrNull() ?: 0 else 0,
            hasReceipt = state.receipt != null || state.hasUnloadedReceipt,
            receipt = state.receipt,
            type = state.type,
            workshop = state.workshop.trim(),
            totalCost = state.totalCost,
            notes = state.notes.trim(),
            items = state.items.map {
                MaintenanceItem(
                    service = it.service.trim(),
                    cost = it.cost.toDouble(),
                    laborCost = it.labor(state.type),
                    notes = it.notes.trim(),
                )
            },
        )
        viewModelScope.launch {
            setState { copy(isSaving = true) }
            maintenanceRepository.saveRecord(record)
                .onSuccess {
                    val known = state.services.map { it.lowercase() }.toSet()
                    serviceRepository.addServices(record.items.map { it.service }.filter { it.lowercase() !in known })
                    navigator.back()
                }
                .onFailure { snackbarManager.showError(it.toErrorMessageRes()) }
            setState { copy(isSaving = false) }
        }
    }

    private fun MaintenanceItem.toForm(type: RecordType) = MaintenanceFormContract.ItemForm(
        id = nextItemId(),
        service = service,
        // Older records of a type without a labor field can still have labor: it becomes part of the cost, so the total stays the same.
        // Added as decimals, because 0.1 + 0.2 as doubles would show as 0.30000000000000004 in the field.
        cost = (if (type.tracksLabor) cost else (cost.toBigDecimal() + laborCost.toBigDecimal()).toDouble()).asInput(),
        laborCost = if (type.tracksLabor) laborCost.asInput() else "",
        notes = notes,
    )

    private fun nextItemId(): Int = ++lastItemId

    private fun Double.asInput(): String =
        if (this % 1.0 == 0.0) toLong().toString() else toString()

    private fun String.decimalOnly(): String {
        var seenDot = false
        return filter { c ->
            when {
                c.isDigit() -> true
                c == '.' && !seenDot -> { seenDot = true; true }
                else -> false
            }
        }
    }
}
