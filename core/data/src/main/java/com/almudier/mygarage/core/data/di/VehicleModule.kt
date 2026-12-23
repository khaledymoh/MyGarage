package com.almudier.mygarage.core.data.di

import com.almudier.mygarage.core.data.maintenance.MaintenanceServiceRepositoryImpl
import com.almudier.mygarage.core.data.settings.AppSettingsRepositoryImpl
import com.almudier.mygarage.core.data.maintenance.MaintenanceRepositoryImpl
import com.almudier.mygarage.core.data.vehicle.VehicleRepositoryImpl
import com.almudier.mygarage.core.domain.settings.AppSettingsRepository
import com.almudier.mygarage.core.domain.maintenance.MaintenanceRepository
import com.almudier.mygarage.core.domain.maintenance.MaintenanceServiceRepository
import com.almudier.mygarage.core.domain.vehicle.VehicleRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VehicleBindsModule {

    @Binds
    @Singleton
    abstract fun bindVehicleRepository(impl: VehicleRepositoryImpl): VehicleRepository

    @Binds
    @Singleton
    abstract fun bindMaintenanceRepository(impl: MaintenanceRepositoryImpl): MaintenanceRepository

    @Binds
    @Singleton
    abstract fun bindMaintenanceServiceRepository(impl: MaintenanceServiceRepositoryImpl): MaintenanceServiceRepository

    @Binds
    @Singleton
    abstract fun bindAppSettingsRepository(impl: AppSettingsRepositoryImpl): AppSettingsRepository
}

@Module
@InstallIn(SingletonComponent::class)
object FirestoreModule {

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
}
