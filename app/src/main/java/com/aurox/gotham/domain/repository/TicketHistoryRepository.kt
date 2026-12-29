package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.ParkingAddress
import java.time.LocalDateTime

interface TicketHistoryRepository {
    /** Three years of alternate side tickets near [address]. Throws rather than return part of them. */
    suspend fun ticketTimes(address: ParkingAddress): List<LocalDateTime>
}
