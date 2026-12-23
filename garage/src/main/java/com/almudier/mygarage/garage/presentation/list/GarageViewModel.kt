package com.almudier.mygarage.garage.presentation.list

import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.settings.api.SettingsRoute
import com.almudier.mygarage.vehicle.api.CarHomeRoute
import com.almudier.mygarage.vehicle.api.VehicleFormRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GarageViewModel @Inject constructor(
    private val navigator: Navigator,
    private val snackbarManager: SnackbarManager,
    private val appSettings: AppSettingsRepository,
    private val vehicleRepository: VehicleRepository,
    private val maintenanceRepository: MaintenanceRepository,
) : BaseMviViewModel<GarageContract.Intent, GarageContract.State, GarageContract.Effect>(GarageContract.State()) {

    private var loadJob: Job? = null

    init {
        vehicleRepository.knownVehicles()?.takeIf { it.isNotEmpty() }?.let { cars -> setState { copy(vehicles = cars) } }
        follow()
        appSettings.serviceIntervals.onEach { setState { copy(intervals = it) } }.launchIn(viewModelScope)
    }

    private fun follow() {
        loadJob?.cancel()
        setState { copy(isLoading = true, loadFailed = false) }
        var isErrorShown = false
        // Without a connection every car can fail at once: one message is enough.
        suspend fun showOnce(error: Throwable) {
            if (isErrorShown) return
            isErrorShown = true
            snackbarManager.showError(error.toErrorMessageRes())
        }
        loadJob = vehicleRepository.observeVehicles()
            .onEach { vehicles ->
                val ids = vehicles.map { it.id }.toSet()
                setState { copy(vehicles = vehicles, records = records.filterKeys { it in ids }, isLoading = false) }
            }
            .flatMapLatest { vehicles ->
                // Each car on its own, so one that is slow or fails doesn't hold back the others.
                vehicles.map { vehicle ->
                    maintenanceRepository.observeRecords(vehicle.id)
                        .onEach { list -> setState { copy(records = records + (vehicle.id to list)) } }
                        .catch { showOnce(it) }
                }.merge()
            }
            .catch { error ->
                setState { copy(isLoading = false, loadFailed = vehicles.isEmpty()) }
                showOnce(error)
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(intent: GarageContract.Intent) {
        when (intent) {
            is GarageContract.Intent.OpenVehicle -> viewModelScope.launch {
                appSettings.selectVehicle(intent.id)
                navigator.replaceAll(CarHomeRoute(intent.id))
            }
            GarageContract.Intent.Retry -> follow()
            GarageContract.Intent.AddVehicle -> navigator.navigate(VehicleFormRoute())
            GarageContract.Intent.OpenSettings -> navigator.navigate(SettingsRoute)
        }
    }
}
