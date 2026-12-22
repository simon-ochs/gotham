package com.aurox.gotham.domain.repository

interface TicketLocationRepository {
    suspend fun enrichPendingTickets()
}
