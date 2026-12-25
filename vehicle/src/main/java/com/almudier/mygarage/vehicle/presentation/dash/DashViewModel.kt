package com.almudier.mygarage.vehicle.presentation.dash

import androidx.lifecycle.viewModelScope
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.vehicle.RecordType
import com.almudier.mygarage.core.presentation.components.snackbar.SnackbarManager
import com.almudier.mygarage.core.presentation.mvi.BaseMviViewModel
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.text.toErrorMessageRes
import com.almudier.mygarage.maintenance.api.MaintenanceDetailRoute
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.vehicle.api.VehicleProfileRoute
import com.almudier.mygarage.vehicle.presentation.common.CarRecordsLoader
import com.almudier.mygarage.vehicle.presentation.common.LogRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashViewModel @Inject constructor(
    private val navigator: Navigator,
    private val loader: CarRecordsLoader,
    private val snackbarManager: SnackbarManager,
    private val logRequests: LogRequests,
    appSettings: AppSettingsRepository,
) : BaseMviViewModel<DashContract.Intent, DashContract.State, DashContract.Effect>(DashContract.State()) {
    private var vehicleId: String? = null
    private var loadJob: Job? = null

    init {
        appSettings.serviceIntervals.onEach { setState { copy(intervals = it) } }.launchIn(viewModelScope)
    }

    override fun onEvent(intent: DashContract.Intent) {
        when (intent) {
            is DashContract.Intent.Load -> load(intent.vehicleId)
            DashContract.Intent.Retry -> vehicleId?.let(::follow)
            DashContract.Intent.OpenProfile -> vehicleId?.let { navigator.navigate(VehicleProfileRoute(it)) }
            DashContract.Intent.SwitchCar -> loader.switchCar()
            DashContract.Intent.AddRecord -> vehicleId?.let { navigator.navigate(MaintenanceFormRoute(it, type = RecordType.MAINTENANCE.storedValue)) }
            is DashContract.Intent.OpenRecord -> vehicleId?.let { navigator.navigate(MaintenanceDetailRoute(it, intent.id)) }
            is DashContract.Intent.OpenLog -> vehicleId?.let { openLog(it, intent.type) }
        }
    }

    private fun openLog(id: String, type: RecordType) {
        logRequests.show(id, type)
        sendEffect(DashContract.Effect.ShowLog)
    }

    private fun load(id: String) {
        if (vehicleId == id) return
        vehicleId = id
        loader.knownCar(id)?.let { car -> setState { copy(vehicle = car) } }
        follow(id)
    }

    private fun follow(id: String) {
        loadJob?.cancel()
        setState { copy(isLoading = true, loadFailed = false) }
        loadJob = loader.observe(id)
            .onEach { data ->
                if (data == null) {
                    viewModelScope.launch { loader.onCarMissing() }
                    return@onEach
                }
                setState { copy(vehicle = data.vehicle, records = data.records, isLoading = false) }
            }
            .catch {
                setState { copy(vehicle = if (isLoading) loader.knownCar(id) ?: vehicle else vehicle, isLoading = false, loadFailed = isLoading) }
                snackbarManager.showError(it.toErrorMessageRes())
            }
            .launchIn(viewModelScope)
    }
}
