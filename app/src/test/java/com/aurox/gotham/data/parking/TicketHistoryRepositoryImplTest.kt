package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.data.remote.dto.AlternateSideTicketDto
import com.aurox.gotham.domain.model.ParkingAddress
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class TicketHistoryRepositoryImplTest {
    private val api = mockk<ParkingApi>()
    private val clock = Clock.fixed(Instant.parse("2026-12-29T15:00:00Z"), ZoneOffset.UTC)
    private val repository = TicketHistoryRepositoryImpl(api, clock)
    private val address = ParkingAddress("110", "1 AVENUE", "Manhattan")

    private fun ticket(date: String, time: String?) = AlternateSideTicketDto("${date}T00:00:00.000", time)

    @Test
    fun `merges three years of datasets, dropping older and unreadable tickets`() = runTest {
        coEvery { api.getTickets(any(), any(), any(), any()) } returns emptyList()
        coEvery { api.getTickets("8zf9-spf8", any(), any(), any()) } returns
            listOf(ticket("2023-12-28", "0836A"), ticket("2023-12-29", "0837A"), ticket("2024-01-02", "bad"))
        coEvery { api.getTickets("pvqr-7yc4", any(), any(), any()) } returns listOf(ticket("2026-11-02", "0840A"))
        assertEquals(
            listOf(LocalDateTime.of(2023, 12, 29, 8, 37), LocalDateTime.of(2026, 11, 2, 8, 40)),
            repository.ticketTimes(address)
        )
    }

    @Test
    fun `fails as a whole when one dataset fails`() = runTest {
        coEvery { api.getTickets(any(), any(), any(), any()) } returns listOf(ticket("2026-01-05", "0836A"))
        coEvery { api.getTickets("m5vz-tzqv", any(), any(), any()) } throws IOException()
        assertTrue(runCatching { repository.ticketTimes(address) }.exceptionOrNull() is IOException)
    }
}
