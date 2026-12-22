package com.aurox.gotham.domain.usecase.location

import com.aurox.gotham.domain.repository.TicketLocationRepository
import javax.inject.Inject

class EnrichTicketLocationsUseCase @Inject constructor(
    private val repository: TicketLocationRepository
) {
    suspend operator fun invoke() = repository.enrichPendingTickets()
}
