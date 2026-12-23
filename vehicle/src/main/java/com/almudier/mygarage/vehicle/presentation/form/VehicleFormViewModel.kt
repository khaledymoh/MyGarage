package com.almudier.mygarage.vehicle.presentation.form

import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.vehicle.Vehicle
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.vehicle.api.VehicleFormRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VehicleFormViewModel @Inject constructor(
    private val navigator: Navigator,
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val snackbarManager: SnackbarManager,
) : BaseMviViewModel<VehicleFormContract.Intent, VehicleFormContract.State, VehicleFormContract.Effect>(VehicleFormContract.State()) {

    private var loadJob: Job? = null

    override fun onEvent(intent: VehicleFormContract.Intent) {
        when (intent) {
            is VehicleFormContract.Intent.Load -> load(intent.id)
            is VehicleFormContract.Intent.Update -> setState {
                when (intent.field) {
                    "manufacturer" -> copy(manufacturer = intent.value)
                    "model" -> copy(model = intent.value)
                    "year" -> copy(year = intent.value.digitsOnly(MAX_YEAR_DIGITS))
                    "trim" -> copy(trim = intent.value)
                    "mileage" -> copy(mileage = intent.value.digitsOnly(MAX_MILEAGE_DIGITS))
                    "plate" -> copy(plate = intent.value)
                    "vin" -> copy(vin = intent.value)
                    "color" -> copy(color = intent.value)
                    "photoUri" -> copy(photoUri = intent.value)
                    else -> this
                }
            }
            VehicleFormContract.Intent.Retry -> retry()
            VehicleFormContract.Intent.Back -> if (uiState.value.hasUnsavedChanges) setState { copy(isAskingToDiscard = true) } else close()
            VehicleFormContract.Intent.KeepEditing -> setState { copy(isAskingToDiscard = false) }
            VehicleFormContract.Intent.Discard -> close()
            VehicleFormContract.Intent.Save -> save()
        }
    }

    /** Nothing counts as unsaved from here on, so that the leaving form doesn't take the next back and ask again. */
    private fun close() {
        setState { copy(original = content(), isAskingToDiscard = false) }
        navigator.back(from = VehicleFormRoute::class)
    }

    private fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

    private fun load(id: String?) {
        if (id == null) {
            setState { if (original == null) copy(original = content()) else this }
            return
        }
        if (uiState.value.vehicleId == id) return
        setState { copy(editing = true, vehicleId = id) }
        read(id)
    }

    private fun retry() {
        val state = uiState.value
        if (state.loadFailed) state.vehicleId?.let(::read)
    }

    private fun read(id: String) {
        loadJob?.cancel()
        setState { copy(isLoading = true, loadFailed = false) }
        loadJob = viewModelScope.launch {
            val vehicle = try {
                vehicleRepository.observeVehicle(id).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                snackbarManager.showError(e.toErrorMessageRes())
                null
            }
            if (vehicle == null) {
                setState { copy(isLoading = false, loadFailed = true) }
                return@launch
            }
            val latestServiceMileage = try {
                maintenanceRepository.observeRecords(id).first().maxOfOrNull { it.mileage } ?: 0
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                0
            }
            setState {
                copy(
                    isLoading = false,
                    manufacturer = vehicle.manufacturer,
                    model = vehicle.model,
                    year = vehicle.year.toString(),
                    trim = vehicle.trim,
                    mileage = maxOf(vehicle.mileage, latestServiceMileage).toString(),
                    minMileage = latestServiceMileage,
                    plate = vehicle.plate,
                    vin = vehicle.vin,
                    color = vehicle.color,
                    photoUri = vehicle.photoUri,
                ).let { it.copy(original = it.content()) }
            }
        }
    }

    private fun save() {
        val state = uiState.value
        if (state.isSaving || state.isLoading || state.loadFailed) return
        if (!state.canSave) {
            setState { copy(showInvalid = true) }
            sendEffect(VehicleFormContract.Effect.SaveRefused)
            return
        }
        val vehicle = Vehicle(
            id = state.vehicleId.orEmpty(),
            manufacturer = state.manufacturer.trim(),
            model = state.model.trim(),
            year = state.year.toInt(),
            trim = state.trim.trim(),
            mileage = state.mileage.toInt(),
            plate = state.plate.trim(),
            vin = state.vin.trim(),
            color = state.color.trim(),
            photoUri = state.photoUri,
        )
        viewModelScope.launch {
            setState { copy(isSaving = true) }
            vehicleRepository.saveVehicle(vehicle)
                .onSuccess { close() }
                .onFailure { snackbarManager.showError(it.toErrorMessageRes()) }
            setState { copy(isSaving = false) }
        }
    }
}

private const val MAX_YEAR_DIGITS = 4
private const val MAX_MILEAGE_DIGITS = 9
