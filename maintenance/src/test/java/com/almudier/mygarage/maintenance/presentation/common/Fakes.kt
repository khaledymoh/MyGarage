package com.almudier.mygarage.maintenance.presentation.common

import androidx.navigation3.runtime.NavKey
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.MaintenanceServiceRepository
import com.almudier.mygarage.core.domain.vehicle.MaintenanceRecord
import com.almudier.mygarage.core.presentation.navigation.NavigationCommand
import com.almudier.mygarage.core.presentation.navigation.Navigator
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Holds one [record] and its [receipt], and answers with [records] for the whole car. Saves and deletions are only noted, and answer with [saveResult] and [deleteResult]. */
class FakeMaintenanceRepository(var record: Flow<MaintenanceRecord?> = emptyFlow()) : MaintenanceRepository {
    var records: Flow<List<MaintenanceRecord>> = emptyFlow()
    var known: MaintenanceRecord? = null
    var receipt: suspend () -> Result<String?> = { Result.success("data:receipt") }
    var saveResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)
    /** Lets a test look at the time between the start and the end of a save. */
    var beforeSaveEnds: suspend () -> Unit = {}
    val saved = mutableListOf<MaintenanceRecord>()
    val deleted = mutableListOf<String>()

    override fun knownRecord(vehicleId: String, recordId: String): MaintenanceRecord? = known
    override fun observeRecords(vehicleId: String): Flow<List<MaintenanceRecord>> = records
    override fun observeRecord(vehicleId: String, recordId: String): Flow<MaintenanceRecord?> = record
    override suspend fun loadReceipt(vehicleId: String, recordId: String): Result<String?> = receipt()

    override suspend fun saveRecord(record: MaintenanceRecord): Result<MaintenanceRecord> {
        saved += record
        beforeSaveEnds()
        return saveResult.map { record }
    }

    override suspend fun deleteRecord(vehicleId: String, recordId: String): Result<Unit> {
        deleted += recordId
        return deleteResult
    }
}

class FakeServiceRepository(services: List<String> = emptyList()) : MaintenanceServiceRepository {
    private val services = MutableStateFlow(services)
    val added = mutableListOf<String>()

    override fun observeServices(): Flow<List<String>> = services
    override suspend fun addServices(names: List<String>) {
        added += names
    }
}

class FakeNavigator : Navigator {
    override val commands: Flow<NavigationCommand> = emptyFlow()
    val opened = mutableListOf<NavKey>()
    var backCount = 0

    override fun navigate(key: NavKey, popUpToInclusive: NavKey?) {
        opened += key
    }

    override fun back(from: KClass<out NavKey>) {
        backCount++
    }

    override fun replaceAll(key: NavKey) = Unit
}
