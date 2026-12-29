package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkingLocation

interface TicketHistoryRepository {
    suspend fun ticketHistory(location: ParkingLocation, rule: AlternateSideRule): List<DayHistory>
}
