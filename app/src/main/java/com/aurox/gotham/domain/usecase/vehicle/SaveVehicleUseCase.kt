package com.aurox.gotham.domain.usecase.vehicle

import com.aurox.gotham.domain.model.UsState
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Saves the user's one vehicle. The parked spot stays when the plate changes, but the old plate's tickets go. */
class SaveVehicleUseCase @Inject constructor(
    private val vehicles: VehicleRepository,
    private val tickets: TicketRepository
) {
    suspend operator fun invoke(licensePlate: String, state: UsState) {
        val vehicle = Vehicle(licensePlate.trim().uppercase(), state)
        require(vehicle.licensePlate.isNotEmpty()) { "Enter your license plate" }
        val previous = vehicles.vehicle.first()
        if (previous == vehicle) return
        if (previous != null) tickets.deleteAllTickets()
        vehicles.save(vehicle)
    }
}
