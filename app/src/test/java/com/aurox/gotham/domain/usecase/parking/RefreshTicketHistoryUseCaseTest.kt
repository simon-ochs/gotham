package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import com.aurox.gotham.testutil.createSpot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class RefreshTicketHistoryUseCaseTest {
    private val history = mockk<TicketHistoryRepository>()
    private val spots = mockk<ParkedSpotRepository>(relaxUnitFun = true)
    private val now = Instant.parse("2026-12-29T15:00:00Z")
    private val refresh = RefreshTicketHistoryUseCase(history, spots, Clock.fixed(now, ZoneOffset.UTC))
    private val address = ParkingAddress("110", "1 AVENUE", "Manhattan")
    private val spot = createSpot(1).copy(address = address)
    private val times = listOf(LocalDateTime.of(2026, 11, 2, 8, 36))

    @Test
    fun `loads missing and week old history`() = runTest {
        coEvery { history.ticketTimes(address) } returns times
        refresh(spot)
        refresh(spot.copy(historyFetchedAt = now - Duration.ofDays(7)))
        coVerify(exactly = 2) { spots.saveHistory(1, address, times, now) }
    }

    @Test
    fun `skips recent history and spots without an address`() = runTest {
        refresh(spot.copy(historyFetchedAt = now - Duration.ofDays(6)))
        refresh(spot.copy(address = null))
        coVerify(exactly = 0) { history.ticketTimes(any()) }
    }

    @Test
    fun `a failed download keeps the saved history`() = runTest {
        coEvery { history.ticketTimes(address) } throws IOException()
        assertTrue(runCatching { refresh(spot) }.exceptionOrNull() is IOException)
        coVerify(exactly = 0) { spots.saveHistory(any(), any(), any(), any()) }
    }
}
