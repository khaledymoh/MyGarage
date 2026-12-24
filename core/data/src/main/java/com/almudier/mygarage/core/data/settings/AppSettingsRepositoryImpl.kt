package com.almudier.mygarage.core.data.settings

import com.almudier.mygarage.core.data.datastore.UserPreferencesDataSource
import com.almudier.mygarage.core.domain.maintenance.DEFAULT_SERVICE_INTERVALS
import com.almudier.mygarage.core.domain.maintenance.ServiceInterval
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.settings.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppSettingsRepositoryImpl @Inject constructor(
    private val preferences: UserPreferencesDataSource,
) : AppSettingsRepository {
    override val selectedVehicleId: Flow<String?> =
        preferences.userPreferences.map { it.selectedVehicleId }.distinctUntilChanged()

    override val currency: Flow<String> =
        preferences.userPreferences.map { it.currency }.distinctUntilChanged()

    override val appearance: Flow<AppearanceMode> =
        preferences.userPreferences.map { AppearanceMode.fromStored(it.appearance) }.distinctUntilChanged()

    override val serviceIntervals: Flow<List<ServiceInterval>> =
        preferences.userPreferences
            .map { prefs -> DEFAULT_SERVICE_INTERVALS.map { it.copy(months = prefs.intervalMonths[it.id] ?: it.months) } }
            .distinctUntilChanged()

    override suspend fun selectVehicle(id: String?) {
        preferences.update { it.copy(selectedVehicleId = id) }
    }

    override suspend fun setCurrency(code: String) {
        preferences.update { it.copy(currency = code) }
    }

    override suspend fun setAppearance(mode: AppearanceMode) {
        preferences.update { it.copy(appearance = mode.storedValue) }
    }

    override suspend fun setIntervalMonths(id: String, months: Int) {
        preferences.update { it.copy(intervalMonths = it.intervalMonths + (id to months.coerceIn(1, 60))) }
    }
}
