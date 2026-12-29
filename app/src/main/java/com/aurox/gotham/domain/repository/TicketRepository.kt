package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.util.Result
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

interface TicketRepository {
    fun getAllTickets(): Flow<List<Ticket>>
    fun observeTicketBySummonsNumber(summonsNumber: String): Flow<Ticket?>
    fun getNewTicketCount(thresholdDate: LocalDateTime): Flow<Int>
    suspend fun markTicketAsSeen(summonsNumber: String)
    suspend fun markAllTicketsAsSeen()
    suspend fun deleteAllTickets()

    /** Saves the city's current records and returns only the tickets that weren't saved before. */
    suspend fun sync(vehicle: Vehicle): Result<List<Ticket>>
    suspend fun getUnpaidReminderTicketCount(): Int
    suspend fun getUnpaidReminderTicketTotal(): Double
    suspend fun setTicketPaidOverride(summonsNumber: String, isEnabled: Boolean)
    suspend fun getDeadlineReminderCandidates(today: LocalDate): List<Ticket>
    suspend fun hasDeadlineReminderEvent(summonsNumber: String, milestoneDay: Int): Boolean
    suspend fun recordDeadlineReminderEvent(summonsNumber: String, milestoneDay: Int, sentAt: Long = System.currentTimeMillis())
}
