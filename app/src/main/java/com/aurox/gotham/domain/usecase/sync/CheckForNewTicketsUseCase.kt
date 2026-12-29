package com.aurox.gotham.domain.usecase.sync

import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.util.Result
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class CheckForNewTicketsUseCase @Inject constructor(
    private val vehicles: VehicleRepository,
    private val tickets: TicketRepository
) {
    /** Returns only the tickets that weren't saved before. */
    suspend operator fun invoke(): Result<List<Ticket>> {
        val vehicle = vehicles.vehicle.first() ?: return Result.Success(emptyList())
        return tickets.sync(vehicle)
    }
}
