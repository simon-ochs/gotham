package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.Suspension
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.testutil.createSpot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ParkingAlertUseCasesTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val spots = mockk<ParkedSpotRepository> {
        every { spot } returns flowOf(createSpot(rule))
    }
    private val suspensions = mockk<SuspensionRepository> { every { suspensions } returns flowOf(emptyMap()) }
    private val settings = mockk<ParkingSettingsRepository> { every { alerts } returns flowOf(AlertSettings()) }
    private val notifier = mockk<ParkingNotifier>(relaxUnitFun = true)

    private fun clock(at: LocalDateTime): Clock =
        ZoneId.of("America/New_York").let { Clock.fixed(at.atZone(it).toInstant(), it) }

    private suspend fun post(at: LocalDateTime, now: LocalDateTime = at) =
        PostDueAlertsUseCase(spots, suspensions, settings, notifier, clock(now))(at)

    private suspend fun check(now: LocalDateTime) =
        CheckSameDaySuspensionUseCase(spots, suspensions, settings, notifier, clock(now))()

    @Test
    fun `an alert never waits for the network`() = runTest {
        coEvery { suspensions.refresh() } coAnswers { awaitCancellation() }
        coEvery { suspensions.checkToday() } coAnswers { awaitCancellation() }
        post(monday.atTime(8, 0))
        coVerify(exactly = 1) { notifier.alert(match { it.suspension == null }) }
    }

    @Test
    fun `a late alert is dropped once restrictions have begun`() = runTest {
        post(monday.atTime(8, 0), now = monday.atTime(8, 31))
        coVerify(exactly = 0) { notifier.alert(any()) }
    }

    @Test
    fun `a new same-day suspension is announced only where the user would have moved`() = runTest {
        val snow = Suspension(monday, "Snow", sameDay = true)
        coEvery { suspensions.checkToday() } returns snow.copy(date = monday.minusDays(1))
        check(monday.minusDays(1).atTime(7, 45))
        coVerify(exactly = 0) { notifier.alert(any()) }
        coEvery { suspensions.checkToday() } returns snow
        check(monday.atTime(7, 45))
        coVerify(exactly = 1) { notifier.alert(any()) }
        coVerify { notifier.alert(match { it.suspension == snow }) }
    }

    @Test
    fun `says nothing when 311 has no news or the window is over`() = runTest {
        coEvery { suspensions.checkToday() } returns null
        check(monday.atTime(7, 45))
        coEvery { suspensions.checkToday() } returns Suspension(monday, "Snow", sameDay = true)
        check(monday.atTime(9, 30))
        coVerify(exactly = 0) { notifier.alert(any()) }
    }
}
