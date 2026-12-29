package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

class RefreshTicketHistoryUseCase @Inject constructor(
    private val history: TicketHistoryRepository,
    private val spots: ParkedSpotRepository,
    private val clock: Clock
) {
    /** Throws if the download fails, leaving any saved history in place. */
    suspend operator fun invoke(spot: ParkedSpot) {
        val address = spot.address ?: return
        val now = clock.instant()
        if (spot.historyFetchedAt != null && Duration.between(spot.historyFetchedAt, now) < MAX_AGE) return
        spots.saveHistory(spot.vehicleId, address, history.ticketTimes(address), now)
    }

    private companion object {
        val MAX_AGE: Duration = Duration.ofDays(7)
    }
}
