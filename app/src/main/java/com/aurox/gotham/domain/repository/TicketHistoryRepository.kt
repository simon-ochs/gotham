package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkingAddress

interface TicketHistoryRepository {
    suspend fun ticketHistory(address: ParkingAddress, rule: AlternateSideRule): List<DayHistory>
}
