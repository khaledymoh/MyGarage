package com.almudier.mygarage.core.domain.settings

import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import kotlinx.coroutines.flow.Flow

/** Device-level app settings: the car the user picked, currency, appearance and service intervals. */
interface AppSettingsRepository {
    val selectedVehicleId: Flow<String?>
    val currency: Flow<String>
    val appearance: Flow<AppearanceMode>
    val serviceIntervals: Flow<List<ServiceInterval>>

    suspend fun selectVehicle(id: String?)
    suspend fun setCurrency(code: String)
    suspend fun setAppearance(mode: AppearanceMode)
    suspend fun setIntervalMonths(id: String, months: Int)
}
