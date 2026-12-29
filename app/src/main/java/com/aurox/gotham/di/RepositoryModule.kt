package com.aurox.gotham.di

import com.aurox.gotham.data.parking.AddressRepositoryImpl
import com.aurox.gotham.data.parking.AlertSchedulerImpl
import com.aurox.gotham.data.parking.LocationProviderImpl
import com.aurox.gotham.data.parking.ParkedSpotRepositoryImpl
import com.aurox.gotham.data.parking.ParkingSettingsRepositoryImpl
import com.aurox.gotham.data.parking.SignRepositoryImpl
import com.aurox.gotham.data.parking.SuspensionRepositoryImpl
import com.aurox.gotham.data.parking.TicketHistoryRepositoryImpl
import com.aurox.gotham.data.repository.TicketLocationRepositoryImpl
import com.aurox.gotham.data.repository.TicketRepositoryImpl
import com.aurox.gotham.data.repository.VehicleRepositoryImpl
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.LocationProvider
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.AddressRepository
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SignRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import com.aurox.gotham.domain.repository.TicketLocationRepository
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.util.notification.ParkingNotifierImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindVehicleRepository(
        vehicleRepositoryImpl: VehicleRepositoryImpl
    ): VehicleRepository

    @Binds
    @Singleton
    abstract fun bindTicketLocationRepository(
        impl: TicketLocationRepositoryImpl
    ): TicketLocationRepository

    @Binds
    @Singleton
    abstract fun bindTicketRepository(
        ticketRepositoryImpl: TicketRepositoryImpl
    ): TicketRepository

    @Binds
    @Singleton
    abstract fun bindSignRepository(impl: SignRepositoryImpl): SignRepository

    @Binds
    @Singleton
    abstract fun bindSuspensionRepository(impl: SuspensionRepositoryImpl): SuspensionRepository

    @Binds
    @Singleton
    abstract fun bindTicketHistoryRepository(impl: TicketHistoryRepositoryImpl): TicketHistoryRepository

    @Binds
    @Singleton
    abstract fun bindParkedSpotRepository(impl: ParkedSpotRepositoryImpl): ParkedSpotRepository

    @Binds
    @Singleton
    abstract fun bindParkingSettingsRepository(impl: ParkingSettingsRepositoryImpl): ParkingSettingsRepository

    @Binds
    @Singleton
    abstract fun bindAddressRepository(impl: AddressRepositoryImpl): AddressRepository

    @Binds
    @Singleton
    abstract fun bindParkingNotifier(impl: ParkingNotifierImpl): ParkingNotifier

    @Binds
    @Singleton
    abstract fun bindLocationProvider(impl: LocationProviderImpl): LocationProvider

    @Binds
    @Singleton
    abstract fun bindAlertScheduler(impl: AlertSchedulerImpl): AlertScheduler
}
