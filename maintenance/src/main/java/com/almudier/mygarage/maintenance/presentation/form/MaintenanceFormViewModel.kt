package com.almudier.mygarage.maintenance.presentation.form

import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.vehicle.MaintenanceItem
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.domain.maintenance.MaintenanceServiceRepository
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.lastDetailing
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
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
    /** The car's records, once read. Only for a new record. */
    private var history: List<MaintenanceRecord>? = null
    /** A quick pick tapped before [history] was there. */
    private var waitingPick: String? = null

    init {
        serviceRepository.observeServices()
            .onEach { services -> setState { copy(services = services) } }
            .catch { }
            .launchIn(viewModelScope)
    }

    override fun onEvent(intent: MaintenanceFormContract.Intent) {
        when (intent) {
            is MaintenanceFormContract.Intent.Load -> load(intent.vehicleId, intent.recordId, intent.type)
            is MaintenanceFormContract.Intent.Update -> change {
                when (intent.field) {
                    "date" -> copy(date = intent.value)
                    "mileage" -> copy(mileage = intent.value.filter(Char::isDigit))
                    "workshop" -> copy(workshop = intent.value)
                    "notes" -> copy(notes = intent.value)
                    else -> this
                }
            }
            is MaintenanceFormContract.Intent.UpdateItem -> change {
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
            is MaintenanceFormContract.Intent.SetType -> setType(intent.type)
            is MaintenanceFormContract.Intent.SetReceipt -> setState { copy(receipt = intent.uri, hasUnloadedReceipt = false) }
            is MaintenanceFormContract.Intent.Preset -> pick(intent.service)
            MaintenanceFormContract.Intent.AddItem -> setState {
                // A new item starts unmarked, unless another field is still waiting to be fixed.
                copy(items = items + MaintenanceFormContract.ItemForm(id = nextItemId()), showMissing = showMissing && missing.isNotEmpty())
            }
            MaintenanceFormContract.Intent.Retry -> retry()
            MaintenanceFormContract.Intent.Back -> if (uiState.value.hasUnsavedChanges) setState { copy(isAskingToDiscard = true) } else close()
            MaintenanceFormContract.Intent.KeepEditing -> setState { copy(isAskingToDiscard = false) }
            MaintenanceFormContract.Intent.Discard -> close()
            MaintenanceFormContract.Intent.Save -> save()
        }
    }

    /** Nothing counts as unsaved from here on, so that the leaving form doesn't take the next back and ask again. */
    private fun close() {
        setState { copy(original = content(), isAskingToDiscard = false) }
        navigator.back(from = MaintenanceFormRoute::class)
    }

    /** For what the user types: a filled-in value they change is theirs from then on. */
    private fun change(edit: MaintenanceFormContract.State.() -> MaintenanceFormContract.State) = setState {
        edit().keepingTyped(before = this)
    }

    private fun setType(type: RecordType) {
        if (type != RecordType.Detailing) waitingPick = null
        setState { (if (type == RecordType.Detailing) this else takeOutFilledIn()).copy(type = type) }
    }

    private fun pick(service: String) {
        setState {
            val first = items.firstOrNull() ?: MaintenanceFormContract.ItemForm()
            copy(items = listOf(first.copy(service = service)) + items.drop(1))
        }
        val state = uiState.value
        if (state.recordId != null || state.type != RecordType.Detailing) return
        val records = history
        if (records == null) waitingPick = service else setState { fillIn(lastDetailing(records, service)) }
    }

    private fun load(vehicleId: String, recordId: String?, type: RecordType?) {
        val key = vehicleId to recordId
        if (loadedKey == key) return
        loadedKey = key
        if (recordId == null) {
            setState {
                copy(vehicleId = vehicleId, recordId = null, date = LocalDate.now().toString(), type = type ?: RecordType.Maintenance)
                    .let { it.copy(original = it.content()) }
            }
            readHistory(vehicleId)
            return
        }
        setState { copy(vehicleId = vehicleId, recordId = recordId) }
        read(vehicleId, recordId)
    }

    /** For the quick picks. When it can't be read they fill in only the service, and nothing is said: the user can type the rest. */
    private fun readHistory(vehicleId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val records = try {
                maintenanceRepository.observeRecords(vehicleId).first()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                return@launch
            }
            history = records
            val service = waitingPick ?: return@launch
            waitingPick = null
            // The user may have chosen another service in the meantime.
            setState { if (items.firstOrNull()?.service == service) fillIn(lastDetailing(records, service)) else this }
        }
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
                ).let { it.copy(original = it.content()) }
            }
            if (record.hasReceipt) loadReceipt(vehicleId, recordId)
        }
    }

    private suspend fun loadReceipt(vehicleId: String, recordId: String) {
        val stored = maintenanceRepository.loadReceipt(vehicleId, recordId).getOrNull() ?: return
        // The user may have picked or removed one in the meantime: theirs stays.
        setState {
            if (!hasUnloadedReceipt) return@setState this
            copy(receipt = stored, hasUnloadedReceipt = false, original = original?.copy(receipt = stored, hasUnloadedReceipt = false))
        }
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
                    close()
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

/** What an amount field shows for a stored amount: "5", not "5.0". */
internal fun Double.asInput(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()
